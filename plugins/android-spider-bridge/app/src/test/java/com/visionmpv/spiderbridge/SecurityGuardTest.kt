package com.visionmpv.spiderbridge

import com.github.catvod.utils.Path
import com.visionmpv.spiderbridge.core.SafeHttp
import com.visionmpv.spiderbridge.core.SecurityGuard
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.InetAddress

class SecurityGuardTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun tokenGenerationAndConstantTimeComparison() {
        val t1 = SecurityGuard.generateToken(24)
        val t2 = SecurityGuard.generateToken(24)
        assertEquals(48, t1.length)
        assertTrue(t1.matches(Regex("^[0-9a-f]{48}$")))
        assertTrue(SecurityGuard.constantTimeEquals(t1, t1))
        assertFalse(SecurityGuard.constantTimeEquals(t1, t2))
        assertFalse(SecurityGuard.constantTimeEquals(t1, ""))
        assertFalse(SecurityGuard.constantTimeEquals(null, t1))
    }

    @Test
    fun loopbackAndTokenExtractionWorkAcrossHeadersAndQuery() {
        assertTrue(SecurityGuard.isLoopbackRemote("127.0.0.1"))
        assertTrue(SecurityGuard.isLoopbackRemote("::1"))
        assertTrue(SecurityGuard.isLoopbackRemote("::ffff:127.0.0.1"))
        assertFalse(SecurityGuard.isLoopbackRemote("192.168.1.25"))

        assertEquals(
            "abc",
            SecurityGuard.extractToken(mapOf("x-vision-bridge-token" to "abc"), emptyMap())
        )
        assertEquals(
            "bearer-tok",
            SecurityGuard.extractToken(mapOf("authorization" to "Bearer bearer-tok"), emptyMap())
        )
        assertEquals(
            "q-tok",
            SecurityGuard.extractToken(emptyMap(), mapOf("token" to "q-tok"))
        )
    }

    @Test
    fun ssrfBlocksPrivateLoopbackMetadataAndNonHttpSchemes() {
        SafeHttp.allowPrivateNetForTest = false
        assertTrue(SafeHttp.isBlockedHostLiteral("localhost"))
        assertTrue(SafeHttp.isBlockedHostLiteral("api.localhost"))
        assertTrue(SafeHttp.isBlockedHostLiteral("metadata.google.internal"))
        assertFalse(SafeHttp.isBlockedHostLiteral("example.com"))

        for (ip in listOf("127.0.0.1", "10.0.0.5", "172.16.0.1", "192.168.1.1", "169.254.169.254", "100.64.0.1", "::1", "fc00::1")) {
            assertTrue("Expected $ip to be blocked", SafeHttp.isBlockedAddress(InetAddress.getByName(ip)))
        }
        assertFalse(SafeHttp.isBlockedAddress(InetAddress.getByName("1.1.1.1")))

        assertThrows(SecurityException::class.java) { SafeHttp.validateUrlSyntax("file:///etc/passwd") }
        assertThrows(SecurityException::class.java) { SafeHttp.validateUrlSyntax("http://localhost:17889/api") }
        assertThrows(SecurityException::class.java) { SafeHttp.validateUrlSyntax("http://metadata.google.internal/computeMetadata/v1/") }
    }

    @Test
    fun pathTraversalAndSiblingPrefixEscapeAreBlocked() {
        val base = File(tmp.root, "TV").apply { mkdirs() }
        val ok = SecurityGuard.resolveSafeChild(base, "sub/cache.txt")
        assertTrue(ok.path.startsWith(base.canonicalPath + File.separator))

        assertThrows(SecurityException::class.java) {
            SecurityGuard.resolveSafeChild(base, "../TV2/evil.txt")
        }
        assertThrows(SecurityException::class.java) {
            Path.safeChild(base, "../TV2/evil.txt")
        }
    }

    @Test
    fun base64CompatRoundTripsStandardAndUrlSafe() {
        val raw = "视界MPV-Vision-T4-Bridge-2026!@#".toByteArray(Charsets.UTF_8)
        val encoded = SecurityGuard.encodeBase64(raw)
        assertArrayEquals(raw, SecurityGuard.decodeBase64(encoded))

        // URL-safe without padding
        val urlSafe = encoded.replace('+', '-').replace('/', '_').trimEnd('=')
        assertArrayEquals(raw, SecurityGuard.decodeBase64(urlSafe))
    }

    @Test
    fun dangerousCatVodShellClassIsIntentionallyAbsent() {
        val present = runCatching { Class.forName("com.github.catvod.utils.Shell") }.isSuccess
        assertFalse("com.github.catvod.utils.Shell must never be bundled", present)
    }
}
