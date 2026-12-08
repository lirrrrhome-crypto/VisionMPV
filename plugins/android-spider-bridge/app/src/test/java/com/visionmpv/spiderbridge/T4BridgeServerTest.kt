package com.visionmpv.spiderbridge

import com.google.gson.JsonParser
import com.visionmpv.spiderbridge.core.BridgeStore
import com.visionmpv.spiderbridge.core.PythonRuntimeAdapter
import com.visionmpv.spiderbridge.core.SecurityGuard
import com.visionmpv.spiderbridge.runtime.QuickJsRuntime
import com.visionmpv.spiderbridge.runtime.SpiderManager
import com.visionmpv.spiderbridge.server.T4BridgeServer
import fi.iki.elonen.NanoHTTPD
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class T4BridgeServerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val http = OkHttpClient()
    private lateinit var store: BridgeStore
    private lateinit var manager: SpiderManager
    private lateinit var server: T4BridgeServer
    private lateinit var baseUrl: String

    @Before
    fun setUp() {
        store = BridgeStore(File(tmp.root, "data"))
        val fakePython = object : PythonRuntimeAdapter {
            override fun isAvailable(): Boolean = true
            override fun runtimeVersion(): String = "3.9.test"
            override fun callSpider(
                siteKey: String,
                scriptFile: File,
                ext: String,
                method: String,
                argsJson: String,
                allowPrivateNet: Boolean
            ): String = """{"class":[{"type_id":"py1","type_name":"Python源"}]}"""
            override fun close() {}
        }
        manager = SpiderManager(
            store = store,
            cacheDir = File(tmp.root, "cache"),
            dexRuntime = null,
            jsRuntime = QuickJsRuntime(),
            pythonAdapter = fakePython
        )
        server = T4BridgeServer(
            bindHost = "127.0.0.1",
            port = 0,
            store = store,
            manager = manager,
            appVersion = "1.0.0-test",
            uiHtmlProvider = { "<html><body>token=__VISION_BOOTSTRAP_TOKEN__</body></html>" }
        )
        server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
        baseUrl = "http://127.0.0.1:${server.activePort()}"
    }

    @After
    fun tearDown() {
        server.stop()
        manager.close()
    }

    @Test
    fun enforcesTokenAuthAndServesHealthUiAndQr() {
        // Missing token -> 401
        val unauth = http.newCall(Request.Builder().url("$baseUrl/health").build()).execute()
        assertEquals(401, unauth.code)
        unauth.close()

        // Local UI is accessible on loopback and injects bootstrap token
        val uiResp = http.newCall(Request.Builder().url("$baseUrl/ui").build()).execute()
        assertEquals(200, uiResp.code)
        val uiBody = uiResp.body?.string().orEmpty()
        assertTrue(uiBody.contains(store.getToken()))
        uiResp.close()

        // Health with Bearer token -> 200
        val healthResp = http.newCall(
            Request.Builder()
                .url("$baseUrl/health")
                .header("Authorization", "Bearer ${store.getToken()}")
                .build()
        ).execute()
        assertEquals(200, healthResp.code)
        val health = JsonParser.parseString(healthResp.body?.string().orEmpty()).asJsonObject
        healthResp.close()
        assertTrue(health.get("ok").asBoolean)
        assertEquals("vision-t4-bridge/1", health.get("protocol").asString)
        assertEquals("android_3in1", health.get("runtime").asString)
        assertFalse(health.get("lanShareEnabled").asBoolean)

        // Pairing QR SVG
        val qrResp = http.newCall(
            Request.Builder()
                .url("$baseUrl/api/qr.svg?token=${store.getToken()}")
                .build()
        ).execute()
        assertEquals(200, qrResp.code)
        val svg = qrResp.body?.string().orEmpty()
        qrResp.close()
        assertTrue(svg.startsWith("<svg"))
    }

    @Test
    fun executesFullT4LifecycleAndRotatesToken() {
        val tok = store.getToken()
        val inlineJs = """
            export default {
              async home() { return { class: [{ type_id: '1', type_name: '电影' }], list: [{ vod_id: 'v1', vod_name: '测试片' }] }; },
              async category(tid, pg, filter, ext) { return { page: Number(pg), list: [{ vod_id: tid + ':' + pg + ':' + (ext.area || ''), vod_name: '分类片' }] }; },
              async detail(id) { return { list: [{ vod_id: id, vod_name: '详情片', vod_play_from: 'HD', vod_play_url: '正片${'$'}https://cdn.example.com/v1.m3u8' }] }; },
              async search(key, quick, pg) { return { page: Number(pg), list: [{ vod_id: 's_' + key, vod_name: key }] }; },
              async play(flag, id) { return { parse: 0, url: id, header: { 'X-From': flag } }; }
            };
        """.trimIndent()

        // 1. Register inline JS site via /api/sites
        val addBody = com.google.gson.Gson().toJson(
            mapOf(
                "key" to "demo_js",
                "name" to "示例 JS 源",
                "type" to 3,
                "api" to "inline.js",
                "inlineScript" to inlineJs
            )
        ).toRequestBody("application/json".toMediaType())
        val addResp = http.newCall(
            Request.Builder().url("$baseUrl/api/sites").header("X-Vision-Bridge-Token", tok).post(addBody).build()
        ).execute()
        assertEquals(200, addResp.code)
        addResp.close()

        // 2. GET /config exports type=4
        val cfgResp = http.newCall(
            Request.Builder().url("$baseUrl/config").header("X-Vision-Bridge-Token", tok).build()
        ).execute()
        assertEquals(200, cfgResp.code)
        val cfg = JsonParser.parseString(cfgResp.body?.string().orEmpty()).asJsonObject
        cfgResp.close()
        val siteObj = cfg.getAsJsonArray("sites")[0].asJsonObject
        assertEquals(4, siteObj.get("type").asInt)
        assertTrue(siteObj.get("api").asString.endsWith("/spider/demo_js"))

        // 3. Home / Category (with base64 ext) / Detail / Search / Play
        val extB64 = SecurityGuard.encodeBase64("""{"area":"cn"}""".toByteArray(Charsets.UTF_8))
        val catResp = http.newCall(
            Request.Builder().url("$baseUrl/spider/demo_js?t=1&pg=3&ext=$extB64").header("X-Vision-Bridge-Token", tok).build()
        ).execute()
        assertEquals(200, catResp.code)
        val cat = JsonParser.parseString(catResp.body?.string().orEmpty()).asJsonObject
        catResp.close()
        assertEquals("1:3:cn", cat.getAsJsonArray("list")[0].asJsonObject.get("vod_id").asString)

        val playResp = http.newCall(
            Request.Builder().url("$baseUrl/spider/demo_js?play=https://cdn.example.com/v1.m3u8&flag=HD")
                .header("X-Vision-Bridge-Token", tok).build()
        ).execute()
        assertEquals(200, playResp.code)
        val play = JsonParser.parseString(playResp.body?.string().orEmpty()).asJsonObject
        playResp.close()
        assertEquals("HD", play.getAsJsonObject("header").get("X-From").asString)

        // 4. Site health test
        val testResp = http.newCall(
            Request.Builder().url("$baseUrl/api/sites/demo_js/test")
                .header("X-Vision-Bridge-Token", tok)
                .post("{}".toRequestBody("application/json".toMediaType())).build()
        ).execute()
        assertEquals(200, testResp.code)
        val testData = JsonParser.parseString(testResp.body?.string().orEmpty()).asJsonObject.getAsJsonObject("data")
        testResp.close()
        assertTrue(testData.get("ok").asBoolean)
        assertEquals(1, testData.get("categoryCount").asInt)

        // 5. Toggle LAN share & rotate token
        val lanResp = http.newCall(
            Request.Builder().url("$baseUrl/api/lan-share")
                .header("X-Vision-Bridge-Token", tok)
                .post("""{"enabled":true}""".toRequestBody("application/json".toMediaType())).build()
        ).execute()
        assertEquals(200, lanResp.code)
        lanResp.close()
        assertTrue(store.state.lanShareEnabled)

        val rotResp = http.newCall(
            Request.Builder().url("$baseUrl/api/token/rotate")
                .header("X-Vision-Bridge-Token", tok)
                .post("{}".toRequestBody("application/json".toMediaType())).build()
        ).execute()
        assertEquals(200, rotResp.code)
        val newToken = JsonParser.parseString(rotResp.body?.string().orEmpty()).asJsonObject
            .getAsJsonObject("data").get("token").asString
        rotResp.close()

        // Old token rejected -> 401; new token accepted -> 200
        val stale = http.newCall(
            Request.Builder().url("$baseUrl/health").header("X-Vision-Bridge-Token", tok).build()
        ).execute()
        assertEquals(401, stale.code)
        stale.close()

        val fresh = http.newCall(
            Request.Builder().url("$baseUrl/health").header("X-Vision-Bridge-Token", newToken).build()
        ).execute()
        assertEquals(200, fresh.code)
        fresh.close()

        // 6. Delete site
        val del = http.newCall(
            Request.Builder().url("$baseUrl/api/sites/demo_js").header("X-Vision-Bridge-Token", newToken).delete().build()
        ).execute()
        assertEquals(200, del.code)
        del.close()
        assertTrue(store.getSites().isEmpty())
    }
}
