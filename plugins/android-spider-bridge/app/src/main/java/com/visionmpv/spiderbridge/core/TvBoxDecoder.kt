package com.visionmpv.spiderbridge.core

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.URI
import java.nio.charset.Charset
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * TVBox subscription decoder supporting:
 * - Plain UTF-8 / GB18030 / JSON5 (comments + trailing commas)
 * - AES-128-CBC ("2423<keyHex>2324<cipherHex><26-hex-iv>") with optional binary prefix
 * - AES-128-ECB ("url;key")
 * - Disguised image/prefix "**<base64>"
 * - Pure Base64 JSON & multi-repo storeHouse/urls
 */
object TvBoxDecoder {

    data class DecodedPayload(val text: String, val method: String)

    data class ParsedConfig(
        val kind: String, // "single" | "storehouse" | "multirepo"
        val method: String,
        val spider: String = "",
        val repos: List<Map<String, String>> = emptyList(),
        val sites: List<SiteEntry> = emptyList(),
        val parses: JsonArray = JsonArray(),
        val flags: JsonArray = JsonArray(),
        val rules: JsonArray = JsonArray(),
        val lives: JsonArray = JsonArray()
    )

    fun splitUrlAndKey(rawUrl: String): Pair<String, String> {
        val s = rawUrl.trim()
        val idx = s.indexOf(';')
        if (idx > 0 && !s.contains(";md5;")) {
            return s.substring(0, idx).trim() to s.substring(idx + 1).trim()
        }
        return s to ""
    }

    private fun padKey16(str: String): ByteArray {
        val out = ByteArray(16) { '0'.code.toByte() }
        val src = str.toByteArray(Charsets.UTF_8)
        System.arraycopy(src, 0, out, 0, minOf(src.size, 16))
        return out
    }

    private fun hexToBytes(hex: String): ByteArray {
        val s = hex.trim()
        val out = ByteArray(s.length / 2)
        var i = 0
        while (i + 1 < s.length) {
            val hi = Character.digit(s[i], 16)
            val lo = Character.digit(s[i + 1], 16)
            if (hi < 0 || lo < 0) throw IllegalArgumentException("Invalid hex")
            out[i / 2] = ((hi shl 4) + lo).toByte()
            i += 2
        }
        return out
    }

    private fun looksLikeJson(text: String): Boolean {
        val t = text.removePrefix("\uFEFF").trim()
        return t.startsWith("{") || t.startsWith("[")
    }

    private fun tryDecodeAesCbc2423(raw: ByteArray): ByteArray? {
        val latin = String(raw, Charsets.ISO_8859_1)
        val start = latin.indexOf("2423")
        if (start < 0) return null
        val cleaned = latin.substring(start).replace(Regex("\\s+"), "")
        val sep = cleaned.indexOf("2324")
        if (sep < 6 || cleaned.length < sep + 4 + 26) return null
        return try {
            val keyStr = String(hexToBytes(cleaned.substring(4, sep)), Charsets.UTF_8).lowercase()
            val ivStr = String(hexToBytes(cleaned.substring(cleaned.length - 26)), Charsets.UTF_8).lowercase()
            val cipherBytes = hexToBytes(cleaned.substring(sep + 4, cleaned.length - 26))
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(padKey16(keyStr), "AES"), IvParameterSpec(padKey16(ivStr)))
            cipher.doFinal(cipherBytes)
        } catch (_: Throwable) {
            null
        }
    }

    private fun tryDecodeAesEcb(raw: ByteArray, keyHint: String): ByteArray? {
        if (keyHint.isEmpty()) return null
        val keySpec = SecretKeySpec(padKey16(keyHint), "AES")
        val text = String(raw, Charsets.UTF_8).trim()
        val candidates = mutableListOf<ByteArray>()
        val noSpace = text.replace(Regex("\\s+"), "")
        if (noSpace.matches(Regex("^[0-9a-fA-F]+$")) && noSpace.length % 32 == 0) {
            runCatching { candidates.add(hexToBytes(noSpace)) }
        }
        runCatching { candidates.add(SecurityGuard.decodeBase64(noSpace)) }
        candidates.add(raw)

        for (buf in candidates) {
            if (buf.isEmpty() || buf.size % 16 != 0) continue
            try {
                val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
                cipher.init(Cipher.DECRYPT_MODE, keySpec)
                val out = cipher.doFinal(buf)
                if (looksLikeJson(String(out, Charsets.UTF_8))) return out
            } catch (_: Throwable) {
            }
        }
        return null
    }

    private fun tryDecodeBase64Star(raw: ByteArray): ByteArray? {
        val limit = minOf(raw.size - 1, 512 * 1024)
        var markerIdx = -1
        for (i in 0 until limit) {
            if (raw[i] == '*'.code.toByte() && raw[i + 1] == '*'.code.toByte()) {
                markerIdx = i
                break
            }
        }
        if (markerIdx < 0) return null
        val b64 = String(raw, markerIdx + 2, raw.size - markerIdx - 2, Charsets.US_ASCII)
            .replace(Regex("\\s+"), "")
        if (b64.length < 16) return null
        return try {
            val decoded = SecurityGuard.decodeBase64(b64)
            val s = String(decoded, Charsets.UTF_8)
            if (looksLikeJson(s) || s.contains("\"sites\"") || s.contains("\"urls\"")) decoded else null
        } catch (_: Throwable) {
            null
        }
    }

    fun decodePayload(rawBytes: ByteArray, ecbKeyHint: String = ""): DecodedPayload {
        var buf = rawBytes
        var keyHint = ecbKeyHint.trim()
        var method = "plain"

        repeat(3) {
            val utf8 = String(buf, Charsets.UTF_8).removePrefix("\uFEFF").trim()
            if (keyHint.isEmpty() && looksLikeJson(utf8)) {
                return DecodedPayload(utf8, method)
            }
            val cbc = tryDecodeAesCbc2423(buf)
            if (cbc != null) {
                buf = cbc
                method = "aes_cbc_2423"
                return@repeat
            }
            if (keyHint.isNotEmpty()) {
                val ecb = tryDecodeAesEcb(buf, keyHint)
                if (ecb != null) {
                    buf = ecb
                    keyHint = ""
                    method = "aes_ecb"
                    return@repeat
                }
            }
            val star = tryDecodeBase64Star(buf)
            if (star != null) {
                buf = star
                method = "base64_star"
                return@repeat
            }
            val compact = utf8.replace(Regex("\\s+"), "")
            if (compact.length >= 24 && compact.matches(Regex("^[A-Za-z0-9+/=]+$"))) {
                val b64 = runCatching { SecurityGuard.decodeBase64(compact) }.getOrNull()
                if (b64 != null && looksLikeJson(String(b64, Charsets.UTF_8))) {
                    buf = b64
                    method = "base64"
                    return@repeat
                }
            }
            return@repeat
        }

        var text = String(buf, Charsets.UTF_8)
        if (text.contains('\uFFFD')) {
            runCatching {
                text = String(buf, Charset.forName("GB18030"))
                if (method == "plain") method = "gb18030"
            }
        }
        return DecodedPayload(text.removePrefix("\uFEFF").trim(), method)
    }

    fun stripJsonComments(src: String): String {
        val input = src.removePrefix("\uFEFF")
        val sb = StringBuilder(input.length)
        var inStr = false
        var escaped = false
        var atLineStart = true
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (inStr) {
                sb.append(ch)
                if (escaped) escaped = false
                else if (ch == '\\') escaped = true
                else if (ch == '"') inStr = false
                i++
                continue
            }
            if (ch == '"') {
                inStr = true
                atLineStart = false
                sb.append(ch)
                i++
                continue
            }
            if (ch == '#' && atLineStart) {
                while (i < input.length && input[i] != '\n') i++
                if (i < input.length) { sb.append('\n'); atLineStart = true; i++ }
                continue
            }
            if (ch == '/' && i + 1 < input.length) {
                if (input[i + 1] == '/') {
                    i += 2
                    while (i < input.length && input[i] != '\n') i++
                    if (i < input.length) { sb.append('\n'); atLineStart = true; i++ }
                    continue
                }
                if (input[i + 1] == '*') {
                    i += 2
                    while (i + 1 < input.length && !(input[i] == '*' && input[i + 1] == '/')) {
                        if (input[i] == '\n') { sb.append('\n'); atLineStart = true }
                        i++
                    }
                    i += 2
                    continue
                }
            }
            if (ch == '\n') atLineStart = true
            else if (ch != ' ' && ch != '\t' && ch != '\r') atLineStart = false
            sb.append(ch)
            i++
        }

        val stripped = sb.toString()
        val out = StringBuilder(stripped.length)
        inStr = false
        escaped = false
        for (idx in stripped.indices) {
            val ch = stripped[idx]
            if (inStr) {
                out.append(ch)
                if (escaped) escaped = false
                else if (ch == '\\') escaped = true
                else if (ch == '"') inStr = false
                continue
            }
            if (ch == '"') {
                inStr = true
                out.append(ch)
                continue
            }
            if (ch == ',') {
                var j = idx + 1
                while (j < stripped.length && stripped[j].isWhitespace()) j++
                if (j < stripped.length && (stripped[j] == '}' || stripped[j] == ']')) continue
            }
            out.append(ch)
        }
        return out.toString()
    }

    fun resolveRelativeRef(baseUrl: String, ref: String): String {
        val s = ref.trim()
        if (s.isEmpty() || baseUrl.isBlank()) return s
        if (s.matches(Regex("^(https?:|file:|csp_|push_agent|clan:|assets:).*", RegexOption.IGNORE_CASE))) {
            return s
        }
        if (s.startsWith("./") || s.startsWith("../") || s.startsWith("/")) {
            return try {
                val md5Idx = s.indexOf(";md5;")
                if (md5Idx > 0) {
                    URI.create(baseUrl).resolve(s.substring(0, md5Idx)).toString() + s.substring(md5Idx)
                } else {
                    URI.create(baseUrl).resolve(s).toString()
                }
            } catch (_: Throwable) {
                s
            }
        }
        return s
    }

    fun detectRuntime(type: Int, api: String): String {
        val clean = api.trim()
        val lower = clean.lowercase().substringBefore('?')
        return when {
            type == 4 -> "t4_passthrough"
            type == 0 || type == 1 -> "cms_passthrough"
            lower.endsWith(".py") || clean.contains(".py?") -> "python"
            lower.endsWith(".js") || lower.endsWith(".mjs") || clean.contains(".js?") -> "js"
            clean.startsWith("csp_") -> "jar"
            else -> "unknown"
        }
    }

    fun parseConfig(rawBytes: ByteArray, sourceUrl: String = "", ecbKey: String = ""): ParsedConfig {
        val decoded = decodePayload(rawBytes, ecbKey)
        val cleaned = stripJsonComments(decoded.text)
        val doc = JsonParser.parseString(cleaned).asJsonObject

        if (doc.has("storeHouse") && doc.get("storeHouse").isJsonArray) {
            val repos = doc.getAsJsonArray("storeHouse").mapNotNull { el ->
                if (!el.isJsonObject) return@mapNotNull null
                val o = el.asJsonObject
                val u = resolveRelativeRef(sourceUrl, safeStr(o, "sourceUrl").ifEmpty { safeStr(o, "url") })
                if (u.isEmpty()) null else mapOf("name" to safeStr(o, "sourceName").ifEmpty { safeStr(o, "name").ifEmpty { "未命名仓库" } }, "url" to u)
            }
            if (repos.isNotEmpty()) return ParsedConfig(kind = "storehouse", method = decoded.method, repos = repos)
        }

        if (doc.has("urls") && doc.get("urls").isJsonArray && !doc.has("sites")) {
            val repos = doc.getAsJsonArray("urls").mapNotNull { el ->
                if (!el.isJsonObject) return@mapNotNull null
                val o = el.asJsonObject
                val u = resolveRelativeRef(sourceUrl, safeStr(o, "url"))
                if (u.isEmpty()) null else mapOf("name" to safeStr(o, "name").ifEmpty { "未命名子仓" }, "url" to u)
            }
            if (repos.isNotEmpty()) return ParsedConfig(kind = "multirepo", method = decoded.method, repos = repos)
        }

        val globalSpider = resolveRelativeRef(sourceUrl, safeStr(doc, "spider"))
        val sites = mutableListOf<SiteEntry>()
        if (doc.has("sites") && doc.get("sites").isJsonArray) {
            doc.getAsJsonArray("sites").forEachIndexed { idx, el ->
                if (!el.isJsonObject) return@forEachIndexed
                val o = el.asJsonObject
                val key = safeStr(o, "key").ifEmpty { "site_${idx + 1}" }
                val name = safeStr(o, "name").ifEmpty { key }
                val type = if (o.has("type") && o.get("type").isJsonPrimitive) runCatching { o.get("type").asInt }.getOrDefault(3) else 3
                val api = resolveRelativeRef(sourceUrl, safeStr(o, "api"))
                val jar = resolveRelativeRef(sourceUrl, safeStr(o, "jar")).ifEmpty { globalSpider }
                val extEl: JsonElement? = o.get("ext")
                val ext = when {
                    extEl == null || extEl.isJsonNull -> ""
                    extEl.isJsonPrimitive -> resolveRelativeRef(sourceUrl, extEl.asString)
                    else -> extEl.toString()
                }
                val runtime = detectRuntime(type, api)
                val headers = parseHeaders(o.get("header") ?: o.get("headers"))
                sites.add(
                    SiteEntry(
                        key = key,
                        name = name,
                        type = type,
                        api = api,
                        ext = ext,
                        jar = jar,
                        runtime = runtime,
                        compatible = runtime != "unknown",
                        searchable = safeInt(o, "searchable", 1) != 0,
                        filterable = safeInt(o, "filterable", 1) != 0,
                        headers = headers
                    )
                )
            }
        }

        return ParsedConfig(
            kind = "single",
            method = decoded.method,
            spider = globalSpider,
            sites = sites,
            parses = if (doc.has("parses") && doc.get("parses").isJsonArray) doc.getAsJsonArray("parses") else JsonArray(),
            flags = if (doc.has("flags") && doc.get("flags").isJsonArray) doc.getAsJsonArray("flags") else JsonArray(),
            rules = if (doc.has("rules") && doc.get("rules").isJsonArray) doc.getAsJsonArray("rules") else JsonArray(),
            lives = if (doc.has("lives") && doc.get("lives").isJsonArray) doc.getAsJsonArray("lives") else JsonArray()
        )
    }

    private fun safeStr(obj: JsonObject, key: String): String {
        val el = obj.get(key) ?: return ""
        return if (el.isJsonPrimitive) el.asString.trim() else ""
    }

    private fun safeInt(obj: JsonObject, key: String, def: Int): Int {
        val el = obj.get(key) ?: return def
        return if (el.isJsonPrimitive) runCatching { el.asInt }.getOrDefault(def) else def
    }

    private fun parseHeaders(el: JsonElement?): Map<String, String> {
        if (el == null || !el.isJsonObject) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for ((k, v) in el.asJsonObject.entrySet()) {
            if (v.isJsonPrimitive) map[k] = v.asString
        }
        return map
    }
}
