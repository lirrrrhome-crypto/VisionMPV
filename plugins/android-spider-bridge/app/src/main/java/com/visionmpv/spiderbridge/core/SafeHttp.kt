package com.visionmpv.spiderbridge.core

import okhttp3.Dns
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketAddress
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

/**
 * SSRF-hardened OkHttpClient shared across .jar, .js, and subscription fetchers.
 * Blocks loopback, RFC1918 private LAN, CGNAT, link-local, and cloud metadata IPs
 * on every initial request and redirect hop.
 */
object SafeHttp {
    @Volatile
    var allowPrivateNetForTest: Boolean = false

    private const val DEFAULT_UA =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val dnsImpl = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            if (!allowPrivateNetForTest && isBlockedHostLiteral(hostname)) {
                throw UnknownHostException("SSRF blocked private/local host: $hostname")
            }
            val resolved = Dns.SYSTEM.lookup(hostname)
            if (allowPrivateNetForTest) return resolved
            for (addr in resolved) {
                if (isBlockedAddress(addr)) {
                    throw UnknownHostException("SSRF blocked private/internal IP ${addr.hostAddress} for $hostname")
                }
            }
            if (resolved.isEmpty()) throw UnknownHostException("No public IP for $hostname")
            return resolved
        }
    }

    /**
     * TCP-layer SSRF guard: OkHttp skips Dns.lookup() for IP literals (e.g. 127.0.0.1 / 169.254.169.254)
     * and redirects to IP literals. Checking inside Socket.connect() blocks private networks unconditionally.
     */
    private val safeSocketFactory: SocketFactory = object : SocketFactory() {
        private val delegate = getDefault()

        private fun checkAddr(addr: InetAddress?) {
            if (!allowPrivateNetForTest && isBlockedAddress(addr)) {
                throw IOException("SSRF blocked private/internal IP ${addr?.hostAddress}")
            }
        }

        override fun createSocket(): Socket = object : Socket() {
            override fun connect(endpoint: SocketAddress?) {
                connect(endpoint, 0)
            }

            override fun connect(endpoint: SocketAddress?, timeout: Int) {
                if (!allowPrivateNetForTest && endpoint is InetSocketAddress) {
                    val addr = endpoint.address ?: InetAddress.getByName(endpoint.hostString)
                    checkAddr(addr)
                }
                super.connect(endpoint, timeout)
            }
        }

        override fun createSocket(host: String?, port: Int): Socket {
            if (!allowPrivateNetForTest) checkAddr(InetAddress.getByName(host))
            return delegate.createSocket(host, port)
        }

        override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket {
            if (!allowPrivateNetForTest) checkAddr(InetAddress.getByName(host))
            return delegate.createSocket(host, port, localHost, localPort)
        }

        override fun createSocket(host: InetAddress?, port: Int): Socket {
            checkAddr(host)
            return delegate.createSocket(host, port)
        }

        override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket {
            checkAddr(address)
            return delegate.createSocket(address, port, localAddress, localPort)
        }
    }

    private val sharedClient: OkHttpClient = OkHttpClient.Builder()
        .dns(dnsImpl)
        .socketFactory(safeSocketFactory)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun client(): OkHttpClient = sharedClient
    fun safeDns(): Dns = dnsImpl

    fun isIpLiteral(host: String): Boolean {
        val h = host.trim().removePrefix("[").removeSuffix("]")
        if (h.isEmpty()) return false
        if (h.contains(':')) return h.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }
        return h.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))
    }

    fun isBlockedHostLiteral(host: String?): Boolean {
        val h = host?.trim()?.lowercase()?.removePrefix("[")?.removeSuffix("]") ?: return true
        if (h.isEmpty()
            || h == "localhost"
            || h.endsWith(".localhost")
            || h.endsWith(".local")
            || h == "metadata.google.internal"
        ) {
            return true
        }
        if (isIpLiteral(h)) {
            return runCatching { isBlockedAddress(InetAddress.getByName(h)) }.getOrDefault(true)
        }
        return false
    }

    fun isBlockedAddress(addr: InetAddress?): Boolean {
        if (addr == null) return true
        if (addr.isAnyLocalAddress
            || addr.isLoopbackAddress
            || addr.isLinkLocalAddress
            || addr.isSiteLocalAddress
            || addr.isMulticastAddress
        ) {
            return true
        }
        val raw = addr.address
        if (addr is Inet4Address && raw.size == 4) {
            val b0 = raw[0].toInt() and 0xFF
            val b1 = raw[1].toInt() and 0xFF
            if (b0 == 0) return true
            if (b0 == 100 && (b1 and 0xC0) == 64) return true // CGNAT 100.64.0.0/10
            if (b0 == 169 && b1 == 254) return true           // Link-local / Cloud metadata
            if (b0 == 198 && (b1 == 18 || b1 == 19)) return true
            if (b0 >= 224) return true
        }
        if (addr is Inet6Address && raw.size == 16) {
            val b0 = raw[0].toInt() and 0xFF
            if ((b0 and 0xFE) == 0xFC) return true            // Unique local fc00::/7
        }
        return false
    }

    fun validateUrlSyntax(rawUrl: String): URI {
        val uri = try {
            URI.create(rawUrl.trim())
        } catch (e: IllegalArgumentException) {
            throw SecurityException("Invalid URL: $rawUrl", e)
        }
        val scheme = uri.scheme?.lowercase() ?: ""
        if (scheme != "http" && scheme != "https") {
            throw SecurityException("Blocked URL protocol: $scheme")
        }
        val host = uri.host ?: throw SecurityException("URL host is empty")
        if (!allowPrivateNetForTest && isBlockedHostLiteral(host)) {
            throw SecurityException("SSRF blocked private/local host: $host")
        }
        return uri
    }

    data class HttpResult(
        val code: Int,
        val body: ByteArray,
        val headers: Map<String, String>,
        val finalUrl: String
    ) {
        val text: String get() = String(body, Charsets.UTF_8)
        val ok: Boolean get() = code in 200..299
    }

    fun fetch(
        rawUrl: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
        contentType: String = "application/json; charset=utf-8",
        maxBytes: Int = 16 * 1024 * 1024
    ): HttpResult {
        validateUrlSyntax(rawUrl)
        val hb = Headers.Builder().add("User-Agent", DEFAULT_UA)
        for ((k, v) in headers) {
            if (k.isNotBlank() && !k.contains('\r') && !k.contains('\n') && !v.contains('\r') && !v.contains('\n')) {
                hb[k] = v
            }
        }
        val rb = Request.Builder().url(rawUrl).headers(hb.build())
        val verb = method.uppercase()
        if (verb == "POST" || verb == "PUT" || verb == "PATCH") {
            rb.method(verb, (body ?: "").toRequestBody(contentType.toMediaType()))
        } else {
            rb.method(verb, null)
        }

        sharedClient.newCall(rb.build()).execute().use { resp ->
            val raw = resp.body?.bytes() ?: ByteArray(0)
            if (raw.size > maxBytes) {
                throw IOException("Response body exceeded limit ($maxBytes bytes)")
            }
            val map = LinkedHashMap<String, String>()
            for (name in resp.headers.names()) {
                map[name.lowercase()] = resp.headers[name].orEmpty()
            }
            return HttpResult(resp.code, raw, map, resp.request.url.toString())
        }
    }
}
