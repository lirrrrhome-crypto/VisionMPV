package com.visionmpv.spiderbridge.core

import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.security.SecureRandom

object SecurityGuard {
    private val rng = SecureRandom()

    fun generateToken(bytes: Int = 24): String {
        val buf = ByteArray(bytes)
        rng.nextBytes(buf)
        val sb = StringBuilder(bytes * 2)
        for (b in buf) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    fun constantTimeEquals(a: String?, b: String?): Boolean {
        if (a.isNullOrEmpty() || b.isNullOrEmpty()) return false
        return MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
    }

    fun extractToken(headers: Map<String, String>, queryParams: Map<String, String>): String {
        val headerToken = headers["x-vision-bridge-token"]?.trim()
        if (!headerToken.isNullOrEmpty()) return headerToken
        val auth = headers["authorization"]?.trim()
        if (auth != null && auth.lowercase().startsWith("bearer ")) {
            val t = auth.substring(7).trim()
            if (t.isNotEmpty()) return t
        }
        return queryParams["token"]?.trim().orEmpty()
    }

    fun isLoopbackRemote(remoteIp: String?): Boolean {
        val ip = remoteIp?.trim().orEmpty()
        return ip == "127.0.0.1" || ip == "::1" || ip == "0:0:0:0:0:0:0:1" || ip == "::ffff:127.0.0.1"
    }

    fun resolveSafeChild(baseDir: File, relativeName: String): File {
        val root = baseDir.canonicalFile
        val candidate = File(root, relativeName).canonicalFile
        if (candidate != root && !candidate.path.startsWith(root.path + File.separator)) {
            throw SecurityException("Path traversal blocked: $relativeName")
        }
        return candidate
    }

    fun detectLanIPv4Addresses(): List<String> {
        val result = mutableListOf<String>()
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        addr.hostAddress?.let { result.add(it) }
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return result
    }

    fun md5Bytes(data: ByteArray): String {
        val md = MessageDigest.getInstance("MD5").digest(data)
        val sb = StringBuilder(md.size * 2)
        for (b in md) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    fun sha256Hex(text: String): String {
        val md = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(md.size * 2)
        for (b in md) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val B64_INV = IntArray(128) { -1 }.apply {
        for (i in B64_ALPHABET.indices) this[B64_ALPHABET[i].code] = i
        this['-'.code] = 62
        this['_'.code] = 63
    }

    /** API 24+ & JVM-test-safe RFC 4648 Base64 encoder (no line wraps). */
    fun encodeBase64(data: ByteArray): String {
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else 0
            out.append(B64_ALPHABET[b0 shr 2])
            out.append(B64_ALPHABET[((b0 and 0x03) shl 4) or (b1 shr 4)])
            out.append(if (i + 1 < data.size) B64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 shr 6)] else '=')
            out.append(if (i + 2 < data.size) B64_ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    /** API 24+ & JVM-test-safe RFC 4648 Base64 decoder (supports standard + URL-safe, skips whitespace). */
    fun decodeBase64(input: String): ByteArray {
        val clean = StringBuilder(input.length)
        for (c in input) {
            if (!c.isWhitespace()) clean.append(c)
        }
        if (clean.isEmpty()) return ByteArray(0)
        while (clean.length % 4 != 0) clean.append('=')

        val buf = java.io.ByteArrayOutputStream((clean.length / 4) * 3)
        var i = 0
        while (i < clean.length) {
            val c0 = clean[i]
            val c1 = clean[i + 1]
            val c2 = clean[i + 2]
            val c3 = clean[i + 3]
            val v0 = if (c0.code < 128) B64_INV[c0.code] else -1
            val v1 = if (c1.code < 128) B64_INV[c1.code] else -1
            val v2 = if (c2 == '=') -2 else if (c2.code < 128) B64_INV[c2.code] else -1
            val v3 = if (c3 == '=') -2 else if (c3.code < 128) B64_INV[c3.code] else -1
            if (v0 < 0 || v1 < 0 || v2 == -1 || v3 == -1) {
                throw IllegalArgumentException("Invalid Base64 sequence")
            }
            buf.write((v0 shl 2) or (v1 shr 4))
            if (v2 >= 0) buf.write(((v1 and 0x0F) shl 4) or (v2 shr 2))
            if (v3 >= 0) buf.write(((v2 and 0x03) shl 6) or v3)
            i += 4
        }
        return buf.toByteArray()
    }
}
