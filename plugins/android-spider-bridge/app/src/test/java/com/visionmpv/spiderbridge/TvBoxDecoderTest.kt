package com.visionmpv.spiderbridge

import com.visionmpv.spiderbridge.core.SecurityGuard
import com.visionmpv.spiderbridge.core.TvBoxDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class TvBoxDecoderTest {

    @Test
    fun parsesJson5WithCommentsTrailingCommasAndRelativeRefs() {
        val raw = """
            // line comment
            # hash comment
            {
              "spider": "./spider.jar;md5;abcd1234",
              /* block comment */
              "sites": [
                {
                  "key": "s_jar",
                  "name": "JAR 源",
                  "type": 3,
                  "api": "csp_Demo",
                  "ext": "./ext/demo.json",
                },
                {
                  "key": "s_js",
                  "name": "JS 源",
                  "type": 3,
                  "api": "./js/drpy2.min.js",
                  "ext": "./js/sample.js",
                },
                {
                  "key": "s_py",
                  "name": "PY 源",
                  "type": 3,
                  "api": "./py/demo.py",
                },
              ],
            }
        """.trimIndent()

        val parsed = TvBoxDecoder.parseConfig(raw.toByteArray(Charsets.UTF_8), "https://example.com/sub/tv.json")
        assertEquals("single", parsed.kind)
        assertEquals("https://example.com/sub/spider.jar;md5;abcd1234", parsed.spider)
        assertEquals(3, parsed.sites.size)

        assertEquals("jar", parsed.sites[0].runtime)
        assertEquals("https://example.com/sub/spider.jar;md5;abcd1234", parsed.sites[0].jar)
        assertEquals("https://example.com/sub/ext/demo.json", parsed.sites[0].ext)

        assertEquals("js", parsed.sites[1].runtime)
        assertEquals("https://example.com/sub/js/drpy2.min.js", parsed.sites[1].api)
        assertEquals("https://example.com/sub/js/sample.js", parsed.sites[1].ext)

        assertEquals("python", parsed.sites[2].runtime)
        assertEquals("https://example.com/sub/py/demo.py", parsed.sites[2].api)
    }

    @Test
    fun decodesDisguisedBase64StarPrefix() {
        val json = """{"sites":[{"key":"a","name":"A","type":3,"api":"https://example.com/a.js"}]}"""
        val prefix = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, '*'.code.toByte(), '*'.code.toByte())
        val encoded = SecurityGuard.encodeBase64(json.toByteArray(Charsets.UTF_8)).toByteArray(Charsets.US_ASCII)
        val parsed = TvBoxDecoder.parseConfig(prefix + encoded)
        assertEquals("base64_star", parsed.method)
        assertEquals(1, parsed.sites.size)
        assertEquals("a", parsed.sites[0].key)
    }

    @Test
    fun decodesAesCbc2423Payload() {
        val json = """{"sites":[{"key":"cbc","name":"CBC","type":3,"api":"https://example.com/c.py"}]}"""
        val keyRaw = "mykey12345678901"
        val ivRaw = "1234567890123" // 13 chars -> 26 hex chars
        val paddedIv = (ivRaw + "000").toByteArray(Charsets.UTF_8)

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(keyRaw.toByteArray(Charsets.UTF_8), "AES"),
            IvParameterSpec(paddedIv)
        )
        val encrypted = cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        val wire = "2423" + toHex(keyRaw.toByteArray(Charsets.UTF_8)) +
            "2324" + toHex(encrypted) + toHex(ivRaw.toByteArray(Charsets.UTF_8))

        val parsed = TvBoxDecoder.parseConfig(wire.toByteArray(Charsets.UTF_8))
        assertEquals("aes_cbc_2423", parsed.method)
        assertEquals(1, parsed.sites.size)
        assertEquals("cbc", parsed.sites[0].key)
        assertEquals("python", parsed.sites[0].runtime)
    }

    @Test
    fun decodesAesEcbWithUrlKey() {
        val (url, key) = TvBoxDecoder.splitUrlAndKey("https://example.com/cfg.bin;secretkey")
        assertEquals("https://example.com/cfg.bin", url)
        assertEquals("secretkey", key)

        val json = """{"sites":[{"key":"ecb","name":"ECB","type":4,"api":"https://example.com/t4"}]}"""
        val keyBytes = ByteArray(16) { '0'.code.toByte() }
        val src = key.toByteArray(Charsets.UTF_8)
        System.arraycopy(src, 0, keyBytes, 0, src.size)
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"))
        val encryptedHex = toHex(cipher.doFinal(json.toByteArray(Charsets.UTF_8)))

        val parsed = TvBoxDecoder.parseConfig(encryptedHex.toByteArray(Charsets.UTF_8), url, key)
        assertEquals("aes_ecb", parsed.method)
        assertEquals("t4_passthrough", parsed.sites[0].runtime)
    }

    @Test
    fun parsesStoreHouseMultiRepo() {
        val raw = """{"storeHouse":[{"sourceName":"主仓","sourceUrl":"./main.json"}]}"""
        val parsed = TvBoxDecoder.parseConfig(raw.toByteArray(Charsets.UTF_8), "https://example.com/root/index.json")
        assertEquals("storehouse", parsed.kind)
        assertEquals(1, parsed.repos.size)
        assertEquals("https://example.com/root/main.json", parsed.repos[0]["url"])
        assertTrue(parsed.sites.isEmpty())
    }

    private fun toHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
}
