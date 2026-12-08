package com.visionmpv.spiderbridge.runtime

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.visionmpv.spiderbridge.core.BridgeStore
import com.visionmpv.spiderbridge.core.ImportSummary
import com.visionmpv.spiderbridge.core.ProxyPayload
import com.visionmpv.spiderbridge.core.PythonRuntimeAdapter
import com.visionmpv.spiderbridge.core.SafeHttp
import com.visionmpv.spiderbridge.core.SecurityGuard
import com.visionmpv.spiderbridge.core.SiteEntry
import com.visionmpv.spiderbridge.core.SiteTestResult
import com.visionmpv.spiderbridge.core.TvBoxDecoder
import java.io.File
import java.net.URI
import java.net.URLEncoder

class SpiderManager(
    val store: BridgeStore,
    cacheDir: File,
    private val dexRuntime: DexJarRuntime?,
    private val jsRuntime: QuickJsRuntime,
    private val pythonAdapter: PythonRuntimeAdapter
) {
    private val gson = Gson()
    private val jarsDir = File(cacheDir, "jars").apply { mkdirs() }
    private val scriptsDir = File(cacheDir, "scripts").apply { mkdirs() }

    fun capabilities(): List<String> = buildList {
        if (dexRuntime != null) add("jar")
        add("js")
        if (pythonAdapter.isAvailable()) add("python")
    }

    fun runtimeStatus(): Map<String, Any> = mapOf(
        "jar" to mapOf(
            "available" to (dexRuntime != null),
            "engine" to "android_art_dex"
        ),
        "js" to mapOf(
            "available" to true,
            "engine" to "quickjs-ng"
        ),
        "python" to mapOf(
            "available" to pythonAdapter.isAvailable(),
            "version" to pythonAdapter.runtimeVersion(),
            "engine" to if (pythonAdapter.isAvailable()) "chaquopy" else "disabled"
        )
    )

    private fun resolveResourceFile(rawSpec: String, dir: File, extFallback: String): File {
        val spec = rawSpec.trim()
        require(spec.isNotEmpty()) { "Resource URL/path is empty" }
        val parts = spec.split(";md5;")
        val clean = parts[0].trim()
        val expectedMd5 = parts.getOrNull(1)?.trim()?.lowercase().orEmpty()

        if (clean.startsWith("http://", true) || clean.startsWith("https://", true)) {
            val hash = SecurityGuard.sha256Hex(clean).take(24)
            val pathExt = runCatching {
                val p = URI.create(clean).path ?: ""
                val dot = p.lastIndexOf('.')
                if (dot >= 0 && dot > p.lastIndexOf('/')) p.substring(dot) else ""
            }.getOrDefault("").ifEmpty { extFallback }
            val target = File(dir, "$hash$pathExt")
            if (target.isFile && (expectedMd5.isEmpty() || SecurityGuard.md5Bytes(target.readBytes()) == expectedMd5)) {
                return target
            }
            val resp = SafeHttp.fetch(clean, maxBytes = 32 * 1024 * 1024)
            if (!resp.ok) throw IllegalStateException("Download failed: HTTP ${resp.code} ($clean)")
            if (expectedMd5.isNotEmpty()) {
                val actual = SecurityGuard.md5Bytes(resp.body)
                if (actual != expectedMd5) throw SecurityException("MD5 mismatch for $clean: expected $expectedMd5, got $actual")
            }
            if (target.exists()) target.setWritable(true)
            target.writeBytes(resp.body)
            return target
        }

        val localPath = if (clean.startsWith("file://", true)) URI.create(clean).path else clean
        val file = File(localPath)
        if (!file.isFile) throw IllegalStateException("Local file not found: $localPath")
        if (expectedMd5.isNotEmpty() && SecurityGuard.md5Bytes(file.readBytes()) != expectedMd5) {
            throw SecurityException("MD5 mismatch for local file: $localPath")
        }
        return file
    }

    fun importSubscription(url: String = "", content: String = "", name: String = ""): ImportSummary {
        val rawBytes: ByteArray
        var baseUrl = ""
        var ecbKey = ""

        when {
            url.isNotBlank() && content.isBlank() -> {
                val (cleanUrl, key) = TvBoxDecoder.splitUrlAndKey(url)
                baseUrl = cleanUrl
                ecbKey = key
                rawBytes = if (cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)) {
                    val resp = SafeHttp.fetch(cleanUrl)
                    if (!resp.ok) throw IllegalStateException("拉取订阅失败：HTTP ${resp.code}")
                    resp.body
                } else {
                    val p = if (cleanUrl.startsWith("file://", true)) URI.create(cleanUrl).path else cleanUrl
                    File(p).readBytes()
                }
            }
            content.isNotBlank() -> {
                rawBytes = content.toByteArray(Charsets.UTF_8)
                baseUrl = url
            }
            else -> throw IllegalArgumentException("请提供订阅地址或 JSON 内容")
        }

        val parsed = TvBoxDecoder.parseConfig(rawBytes, baseUrl, ecbKey)
        if (parsed.kind == "storehouse" || parsed.kind == "multirepo") {
            return ImportSummary(
                kind = parsed.kind,
                method = parsed.method,
                repos = parsed.repos,
                warnings = listOf("检测到多仓清单，请选择一个子仓链接导入")
            )
        }

        val warnings = mutableListOf<String>()
        val evaluated = parsed.sites.map { s ->
            when (s.runtime) {
                "python" -> if (!pythonAdapter.isAvailable()) {
                    val w = "当前为 Lite 轻量化插件，不含 Python 引擎（请安装 Full 三合一版或连 PC Companion）"
                    warnings.add("[${s.name}] $w")
                    s.copy(compatible = false, warning = w, subscriptionName = name.ifEmpty { baseUrl })
                } else s.copy(compatible = true, subscriptionName = name.ifEmpty { baseUrl })

                "jar" -> if (dexRuntime == null) {
                    val w = "DEX 引擎未初始化"
                    warnings.add("[${s.name}] $w")
                    s.copy(compatible = false, warning = w, subscriptionName = name.ifEmpty { baseUrl })
                } else if (s.jar.isBlank()) {
                    val w = "缺少 spider JAR 地址"
                    warnings.add("[${s.name}] $w")
                    s.copy(compatible = false, warning = w, subscriptionName = name.ifEmpty { baseUrl })
                } else s.copy(compatible = true, subscriptionName = name.ifEmpty { baseUrl })

                "js", "t4_passthrough" -> s.copy(compatible = true, subscriptionName = name.ifEmpty { baseUrl })
                "cms_passthrough" -> {
                    val w = "AppleCMS (type 0/1) 可直接导入 VisionMPV 主程序，无需经过插件桥接"
                    warnings.add("[${s.name}] $w")
                    s.copy(compatible = false, warning = w, subscriptionName = name.ifEmpty { baseUrl })
                }
                else -> {
                    val w = "暂不支持的源类型 (${s.runtime})"
                    warnings.add("[${s.name}] $w")
                    s.copy(compatible = false, warning = w, subscriptionName = name.ifEmpty { baseUrl })
                }
            }
        }

        store.upsertSites(
            evaluated,
            parsesJson = parsed.parses.toString(),
            flagsJson = parsed.flags.toString(),
            rulesJson = parsed.rules.toString(),
            livesJson = parsed.lives.toString()
        )
        val ready = evaluated.count { it.compatible }
        return ImportSummary(
            kind = "single",
            method = parsed.method,
            totalSites = evaluated.size,
            readyCount = ready,
            incompatibleCount = evaluated.size - ready,
            sites = evaluated,
            warnings = warnings
        )
    }

    fun callSite(siteKey: String, method: String, args: Map<String, Any?> = emptyMap()): Any? {
        val site = store.getSite(siteKey) ?: throw NoSuchElementException("Site not found: $siteKey")
        return when (site.runtime) {
            "js" -> {
                val scriptCode = site.inlineScript ?: run {
                    val useExt = site.api.substringAfterLast('/').contains("drpy", true) &&
                        site.ext.lowercase().substringBefore('?').endsWith(".js")
                    val target = if (useExt) site.ext else site.api
                    resolveResourceFile(target, scriptsDir, ".js").readText(Charsets.UTF_8)
                }
                jsRuntime.call(site.key, scriptCode, site.ext, method, args)
            }
            "python" -> {
                val scriptFile = resolveResourceFile(site.api, scriptsDir, ".py")
                val raw = pythonAdapter.callSpider(
                    site.key,
                    scriptFile,
                    site.ext,
                    method,
                    gson.toJson(args),
                    SafeHttp.allowPrivateNetForTest
                )
                if (method == "proxy") parseProxyJson(raw) else raw
            }
            "jar" -> {
                val dex = dexRuntime ?: throw IllegalStateException("Android DEX runtime unavailable")
                val jarFile = resolveResourceFile(site.jar, jarsDir, ".jar")
                val res = dex.call(site.key, site.api, site.ext, jarFile, method, args)
                if (method == "home" && res is Map<*, *>) {
                    mergeHomeJson(res["home"]?.toString().orEmpty(), res["homeVideo"]?.toString().orEmpty())
                } else {
                    res
                }
            }
            "t4_passthrough" -> callT4Passthrough(site, method, args)
            else -> throw IllegalStateException("Unsupported runtime: ${site.runtime}")
        }
    }

    private fun mergeHomeJson(homeRaw: String, homeVideoRaw: String): String {
        val homeObj = runCatching { JsonParser.parseString(homeRaw).asJsonObject }.getOrNull() ?: JsonObject()
        if (!homeObj.has("list") || homeObj.getAsJsonArray("list").size() == 0) {
            val hvObj = runCatching { JsonParser.parseString(homeVideoRaw).asJsonObject }.getOrNull()
            if (hvObj != null && hvObj.has("list") && hvObj.get("list").isJsonArray) {
                homeObj.add("list", hvObj.getAsJsonArray("list"))
            }
        }
        return homeObj.toString()
    }

    private fun parseProxyJson(raw: String): ProxyPayload? {
        val obj = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull() ?: return null
        if (!obj.has("status")) return null
        val status = obj.get("status").asInt
        val ctype = if (obj.has("contentType")) obj.get("contentType").asString else "application/octet-stream"
        val bytes = when {
            obj.has("bodyBase64") -> SecurityGuard.decodeBase64(obj.get("bodyBase64").asString)
            obj.has("bodyText") -> obj.get("bodyText").asString.toByteArray(Charsets.UTF_8)
            else -> ByteArray(0)
        }
        return ProxyPayload(status, ctype, bytes)
    }

    private fun callT4Passthrough(site: SiteEntry, method: String, args: Map<String, Any?>): String {
        val sb = StringBuilder(site.api)
        val sep = if (site.api.contains("?")) "&" else "?"
        when (method) {
            "home" -> sb.append(sep).append("filter=true")
            "category" -> sb.append(sep).append("t=").append(enc(args["tid"])).append("&pg=").append(enc(args["pg"] ?: "1"))
            "detail" -> {
                @Suppress("UNCHECKED_CAST")
                val ids = (args["ids"] as? List<String>)?.joinToString(",") ?: args["ids"]?.toString().orEmpty()
                sb.append(sep).append("ids=").append(enc(ids))
            }
            "search" -> sb.append(sep).append("wd=").append(enc(args["key"])).append("&pg=").append(enc(args["pg"] ?: "1"))
            "player" -> sb.append(sep).append("play=").append(enc(args["id"])).append("&flag=").append(enc(args["flag"]))
        }
        val resp = SafeHttp.fetch(sb.toString(), headers = site.headers)
        if (!resp.ok) throw IllegalStateException("Upstream T4 HTTP ${resp.code}")
        return resp.text
    }

    private fun enc(v: Any?): String = URLEncoder.encode(v?.toString().orEmpty(), "UTF-8")

    fun testSite(siteKey: String): SiteTestResult {
        val start = System.currentTimeMillis()
        return try {
            val raw = callSite(siteKey, "home", mapOf("filter" to true))?.toString() ?: "{}"
            val obj = JsonParser.parseString(raw).asJsonObject
            val cats = if (obj.has("class") && obj.get("class").isJsonArray) obj.getAsJsonArray("class").size() else 0
            val items = if (obj.has("list") && obj.get("list").isJsonArray) obj.getAsJsonArray("list").size() else 0
            SiteTestResult(ok = true, siteKey = siteKey, latencyMs = System.currentTimeMillis() - start, categoryCount = cats, sampleCount = items)
        } catch (e: Throwable) {
            SiteTestResult(ok = false, siteKey = siteKey, latencyMs = System.currentTimeMillis() - start, error = e.message ?: e.javaClass.simpleName)
        }
    }

    fun exportT4Config(baseOrigin: String): String {
        val cleanBase = baseOrigin.trimEnd('/')
        val out = JsonObject()
        out.addProperty("spider", "")
        val sitesArr = com.google.gson.JsonArray()
        for (s in store.getSites().filter { it.compatible }) {
            val item = JsonObject()
            item.addProperty("key", s.key)
            item.addProperty("name", s.name)
            item.addProperty("type", 4)
            item.addProperty("api", "$cleanBase/spider/${URLEncoder.encode(s.key, "UTF-8")}")
            item.addProperty("searchable", if (s.searchable) 1 else 0)
            item.addProperty("quickSearch", if (s.searchable) 1 else 0)
            item.addProperty("filterable", if (s.filterable) 1 else 0)
            sitesArr.add(item)
        }
        out.add("sites", sitesArr)
        out.add("parses", runCatching { JsonParser.parseString(store.state.parsesJson) }.getOrDefault(com.google.gson.JsonArray()))
        out.add("flags", runCatching { JsonParser.parseString(store.state.flagsJson) }.getOrDefault(com.google.gson.JsonArray()))
        out.add("rules", runCatching { JsonParser.parseString(store.state.rulesJson) }.getOrDefault(com.google.gson.JsonArray()))
        out.add("lives", runCatching { JsonParser.parseString(store.state.livesJson) }.getOrDefault(com.google.gson.JsonArray()))
        return out.toString()
    }

    fun close() {
        dexRuntime?.close()
        pythonAdapter.close()
    }
}
