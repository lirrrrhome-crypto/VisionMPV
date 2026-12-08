package com.visionmpv.spiderbridge.server

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.visionmpv.spiderbridge.core.BridgeStore
import com.visionmpv.spiderbridge.core.PairingQr
import com.visionmpv.spiderbridge.core.ProxyPayload
import com.visionmpv.spiderbridge.core.SecurityGuard
import com.visionmpv.spiderbridge.core.SiteEntry
import com.visionmpv.spiderbridge.core.TvBoxDecoder
import com.visionmpv.spiderbridge.runtime.SpiderManager
import fi.iki.elonen.NanoHTTPD
import java.io.ByteArrayInputStream
import java.net.URLDecoder

/**
 * Embedded HTTP gateway implementing Vision T4 Bridge v1 on Android / Android TV.
 *
 * Security model:
 * - Binds 127.0.0.1 by default; LAN sharing must be explicitly enabled by the user.
 * - Rejects non-loopback requests with 403 while LAN sharing is off (defense in depth).
 * - Requires a constant-time verified 48-hex bridge token on every API & T4 endpoint.
 * - Restricts control UI and destructive/config mutations strictly to localhost.
 */
class T4BridgeServer(
    private val bindHost: String?,
    port: Int,
    private val store: BridgeStore,
    private val manager: SpiderManager,
    private val appVersion: String = "1.0.0",
    private val uiHtmlProvider: () -> String = { FALLBACK_UI_HTML },
    private val onLanShareToggled: ((Boolean) -> Unit)? = null
) : NanoHTTPD(bindHost, port) {

    private val gson = Gson()

    override fun serve(session: IHTTPSession): Response {
        val pathname = session.uri.orEmpty().ifEmpty { "/" }
        val method = session.method
        val headers = session.headers ?: emptyMap()
        val query = flattenParams(session.parameters)
        val remoteIp = session.remoteIpAddress ?: headers["remote-addr"]
        val isLocal = SecurityGuard.isLoopbackRemote(remoteIp)

        if (!isLocal && !store.state.lanShareEnabled) {
            return jsonResponse(
                Response.Status.FORBIDDEN,
                mapOf("ok" to false, "error" to "LAN sharing is disabled. Enable it in Vision Spider Bridge.")
            )
        }

        if ((pathname == "/" || pathname == "/ui") && method == Method.GET) {
            if (!isLocal) {
                return jsonResponse(
                    Response.Status.FORBIDDEN,
                    mapOf("ok" to false, "error" to "Control panel is restricted to localhost")
                )
            }
            val html = uiHtmlProvider().replace("__VISION_BOOTSTRAP_TOKEN__", gson.toJson(store.getToken()))
            return textResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        }

        val providedToken = SecurityGuard.extractToken(headers, query)
        if (!SecurityGuard.constantTimeEquals(providedToken, store.getToken())) {
            return jsonResponse(
                Response.Status.UNAUTHORIZED,
                mapOf("ok" to false, "error" to "Unauthorized: missing or invalid bridge token")
            )
        }

        return try {
            when {
                // ---- Vision T4 Bridge v1 Standard Endpoints ----
                pathname == "/health" && method == Method.GET -> handleHealth()
                pathname == "/config" && method == Method.GET -> handleConfig(headers)
                pathname.startsWith("/spider/") && method == Method.GET -> handleSpider(pathname, query)
                pathname.startsWith("/proxy/") && method == Method.GET -> handleProxy(pathname, query)

                // ---- Control Plane Endpoints ----
                pathname == "/api/status" && method == Method.GET -> handleStatus(isLocal)
                pathname == "/api/qr.svg" && method == Method.GET -> handleQrSvg()

                !isLocal -> jsonResponse(
                    Response.Status.FORBIDDEN,
                    mapOf("ok" to false, "error" to "Management mutations are restricted to localhost")
                )

                pathname == "/api/subscriptions/import" && method == Method.POST -> handleImport(session)
                pathname == "/api/sites" && method == Method.GET -> jsonResponse(
                    Response.Status.OK,
                    mapOf("ok" to true, "data" to store.getSites())
                )
                pathname == "/api/sites" && method == Method.POST -> handleUpsertSite(session)
                pathname.startsWith("/api/sites/") && pathname.endsWith("/test") && method == Method.POST -> {
                    drainBody(session)
                    val key = urlDecode(pathname.removePrefix("/api/sites/").removeSuffix("/test"))
                    jsonResponse(Response.Status.OK, mapOf("ok" to true, "data" to manager.testSite(key)))
                }
                pathname.startsWith("/api/sites/") && method == Method.DELETE -> {
                    val key = urlDecode(pathname.removePrefix("/api/sites/"))
                    val removed = store.removeSite(key)
                    if (removed) {
                        jsonResponse(Response.Status.OK, mapOf("ok" to true))
                    } else {
                        jsonResponse(Response.Status.NOT_FOUND, mapOf("ok" to false, "error" to "Site not found"))
                    }
                }
                pathname == "/api/lan-share" && method == Method.POST -> handleLanShare(session)
                pathname == "/api/token/rotate" && method == Method.POST -> {
                    drainBody(session)
                    val next = store.rotateToken()
                    jsonResponse(Response.Status.OK, mapOf("ok" to true, "data" to mapOf("token" to next)))
                }

                else -> jsonResponse(
                    Response.Status.NOT_FOUND,
                    mapOf("ok" to false, "error" to "Unknown endpoint: $pathname")
                )
            }
        } catch (e: NoSuchElementException) {
            jsonResponse(Response.Status.NOT_FOUND, mapOf("ok" to false, "error" to (e.message ?: "Not found")))
        } catch (e: IllegalArgumentException) {
            jsonResponse(Response.Status.BAD_REQUEST, mapOf("ok" to false, "error" to (e.message ?: "Bad request")))
        } catch (e: SecurityException) {
            jsonResponse(Response.Status.FORBIDDEN, mapOf("ok" to false, "error" to (e.message ?: "Forbidden")))
        } catch (e: Throwable) {
            jsonResponse(
                Response.Status.INTERNAL_ERROR,
                mapOf("ok" to false, "error" to (e.message ?: e.javaClass.simpleName))
            )
        }
    }

    private fun handleHealth(): Response {
        val sitesCount = store.getSites().count { it.compatible }
        val caps = manager.capabilities()
        val runtimeLabel = if (caps.contains("python")) "android_3in1" else "android_dex"
        return jsonResponse(
            Response.Status.OK,
            linkedMapOf(
                "ok" to true,
                "protocol" to "vision-t4-bridge/1",
                "version" to appVersion,
                "runtime" to runtimeLabel,
                "capabilities" to caps,
                "lanShareEnabled" to store.state.lanShareEnabled,
                "sitesCount" to sitesCount,
                "runtimes" to manager.runtimeStatus()
            )
        )
    }

    private fun handleConfig(headers: Map<String, String>): Response {
        val port = activePort()
        val host = headers["host"]?.trim().takeIf { !it.isNullOrEmpty() } ?: "127.0.0.1:$port"
        val json = manager.exportT4Config("http://$host")
        return textResponse(Response.Status.OK, "application/json; charset=utf-8", json)
    }

    private fun handleSpider(pathname: String, query: Map<String, String>): Response {
        val siteKey = urlDecode(pathname.removePrefix("/spider/"))
        if (query["do"] == "proxy") {
            return dispatchProxy(siteKey, query)
        }
        val out: Any? = when {
            query.containsKey("play") -> manager.callSite(
                siteKey,
                "player",
                mapOf("id" to query["play"].orEmpty(), "flag" to query["flag"].orEmpty(), "vipFlags" to emptyList<String>())
            )
            query.containsKey("ids") -> {
                val ids = query["ids"].orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
                manager.callSite(siteKey, "detail", mapOf("ids" to ids))
            }
            query.containsKey("wd") -> manager.callSite(
                siteKey,
                "search",
                mapOf(
                    "key" to query["wd"].orEmpty(),
                    "quick" to (query["quick"] == "true" || query["quick"] == "1"),
                    "pg" to query["pg"].orEmpty().ifEmpty { "1" }
                )
            )
            query.containsKey("t") -> {
                val extMap = parseExtendQuery(query["ext"] ?: query["f"].orEmpty())
                manager.callSite(
                    siteKey,
                    "category",
                    mapOf(
                        "tid" to query["t"].orEmpty(),
                        "pg" to query["pg"].orEmpty().ifEmpty { "1" },
                        "filter" to extMap.isNotEmpty(),
                        "extend" to extMap
                    )
                )
            }
            else -> manager.callSite(
                siteKey,
                "home",
                mapOf("filter" to (query["filter"] != "false"))
            )
        }
        val raw = when (out) {
            null -> "{}"
            is String -> out.ifBlank { "{}" }
            else -> gson.toJson(out)
        }
        return textResponse(Response.Status.OK, "application/json; charset=utf-8", raw)
    }

    private fun handleProxy(pathname: String, query: Map<String, String>): Response {
        val siteKey = urlDecode(pathname.removePrefix("/proxy/"))
        return dispatchProxy(siteKey, query)
    }

    private fun dispatchProxy(siteKey: String, query: Map<String, String>): Response {
        val filtered = LinkedHashMap<String, String>()
        for ((k, v) in query) {
            if (k != "token") filtered[k] = v
        }
        val res = manager.callSite(siteKey, "proxy", mapOf("params" to filtered)) as? ProxyPayload
            ?: return textResponse(Response.Status.NOT_FOUND, "text/plain; charset=utf-8", "Not found")
        val status = Response.Status.lookup(res.status) ?: Response.Status.OK
        val resp = newFixedLengthResponse(status, res.contentType, ByteArrayInputStream(res.bytes), res.bytes.size.toLong())
        resp.addHeader("Cache-Control", "no-store")
        return resp
    }

    private fun handleStatus(isLocal: Boolean): Response {
        val port = activePort()
        val lanIps = SecurityGuard.detectLanIPv4Addresses()
        val primaryLan = lanIps.firstOrNull() ?: "127.0.0.1"
        val data = linkedMapOf<String, Any?>(
            "version" to appVersion,
            "port" to port,
            "lanShareEnabled" to store.state.lanShareEnabled,
            "localOrigin" to "http://127.0.0.1:$port",
            "lanOrigin" to "http://$primaryLan:$port",
            "lanAddresses" to lanIps,
            "capabilities" to manager.capabilities(),
            "runtimes" to manager.runtimeStatus(),
            "sites" to store.getSites()
        )
        if (isLocal) {
            data["token"] = store.getToken()
        }
        return jsonResponse(Response.Status.OK, mapOf("ok" to true, "data" to data))
    }

    private fun handleQrSvg(): Response {
        val port = activePort()
        val lanIps = SecurityGuard.detectLanIPv4Addresses()
        val host = if (store.state.lanShareEnabled && lanIps.isNotEmpty()) lanIps.first() else "127.0.0.1"
        val payload = PairingQr.buildPayloadJson("http://$host:$port", store.getToken())
        val svg = PairingQr.generateSvg(payload)
        return textResponse(Response.Status.OK, "image/svg+xml; charset=utf-8", svg)
    }

    private fun handleImport(session: IHTTPSession): Response {
        val body = readJsonBody(session)
        val url = body.stringOrEmpty("url")
        val content = body.stringOrEmpty("content")
        val name = body.stringOrEmpty("name")
        val summary = manager.importSubscription(url = url, content = content, name = name)
        return jsonResponse(Response.Status.OK, mapOf("ok" to true, "data" to summary))
    }

    private fun handleUpsertSite(session: IHTTPSession): Response {
        val body = readJsonBody(session)
        val key = body.stringOrEmpty("key")
        val api = body.stringOrEmpty("api")
        if (key.isEmpty() || api.isEmpty()) {
            throw IllegalArgumentException("Missing required fields: key, api")
        }
        val type = if (body.has("type") && body.get("type").isJsonPrimitive) {
            runCatching { body.get("type").asInt }.getOrDefault(3)
        } else 3
        val extEl: JsonElement? = body.get("ext")
        val ext = when {
            extEl == null || extEl.isJsonNull -> ""
            extEl.isJsonPrimitive -> extEl.asString
            else -> extEl.toString()
        }
        val runtime = body.stringOrEmpty("runtime").ifEmpty { TvBoxDecoder.detectRuntime(type, api) }
        val site = SiteEntry(
            key = key,
            name = body.stringOrEmpty("name").ifEmpty { key },
            type = type,
            api = api,
            ext = ext,
            jar = body.stringOrEmpty("jar"),
            runtime = runtime,
            compatible = true,
            searchable = !body.has("searchable") || body.get("searchable").asBoolean,
            filterable = !body.has("filterable") || body.get("filterable").asBoolean,
            inlineScript = body.stringOrEmpty("inlineScript").ifEmpty { null }
        )
        store.upsertSites(listOf(site))
        return jsonResponse(Response.Status.OK, mapOf("ok" to true, "data" to store.getSite(key)))
    }

    private fun handleLanShare(session: IHTTPSession): Response {
        val body = readJsonBody(session)
        val enabled = body.has("enabled") && body.get("enabled").isJsonPrimitive && body.get("enabled").asBoolean
        val next = store.setLanShare(enabled)
        onLanShareToggled?.invoke(next)
        val restartRequired = next && (bindHost == "127.0.0.1" || bindHost == "::1") && onLanShareToggled == null
        return jsonResponse(
            Response.Status.OK,
            mapOf("ok" to true, "data" to mapOf("lanShareEnabled" to next, "restartRequired" to restartRequired))
        )
    }

    fun activePort(): Int {
        val p = listeningPort
        return if (p > 0) p else store.state.port
    }

    private fun drainBody(session: IHTTPSession) {
        runCatching { session.parseBody(HashMap()) }
    }

    private fun readJsonBody(session: IHTTPSession): JsonObject {
        val files = HashMap<String, String>()
        session.parseBody(files)
        val raw = files["postData"]?.trim().orEmpty()
        if (raw.isEmpty()) return JsonObject()
        val parsed = JsonParser.parseString(raw)
        if (!parsed.isJsonObject) throw IllegalArgumentException("Expected JSON object body")
        return parsed.asJsonObject
    }

    private fun JsonObject.stringOrEmpty(field: String): String {
        val el = get(field) ?: return ""
        return if (el.isJsonPrimitive) el.asString.trim() else ""
    }

    private fun flattenParams(params: Map<String, List<String>>?): Map<String, String> {
        if (params.isNullOrEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String>(params.size)
        for ((k, list) in params) {
            out[k] = list.firstOrNull().orEmpty()
        }
        return out
    }

    private fun parseExtendQuery(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val candidates = mutableListOf<String>()
        runCatching {
            val decoded = String(SecurityGuard.decodeBase64(raw), Charsets.UTF_8).trim()
            if (decoded.startsWith("{")) candidates.add(decoded)
        }
        if (raw.trim().startsWith("{")) candidates.add(raw.trim())
        for (c in candidates) {
            val obj = runCatching { JsonParser.parseString(c).asJsonObject }.getOrNull() ?: continue
            val map = LinkedHashMap<String, String>()
            for ((k, v) in obj.entrySet()) {
                if (v.isJsonPrimitive) map[k] = v.asString
            }
            return map
        }
        return emptyMap()
    }

    private fun urlDecode(s: String): String = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)

    private fun jsonResponse(status: Response.Status, payload: Any): Response =
        textResponse(status, "application/json; charset=utf-8", gson.toJson(payload))

    private fun textResponse(status: Response.Status, mime: String, body: String): Response {
        val resp = newFixedLengthResponse(status, mime, body)
        resp.addHeader("Cache-Control", "no-store")
        return resp
    }

    companion object {
        private const val FALLBACK_UI_HTML =
            "<!doctype html><html><head><meta charset='utf-8'><title>Vision Spider Bridge</title></head>" +
                "<body><p>Vision Spider Bridge is running.</p></body></html>"
    }
}
