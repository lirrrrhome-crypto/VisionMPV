package com.visionmpv.spiderbridge

import com.google.gson.JsonParser
import com.visionmpv.spiderbridge.core.SafeHttp
import com.visionmpv.spiderbridge.runtime.QuickJsRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickJsRuntimeTest {

    private val runtime = QuickJsRuntime()

    @Test
    fun executesDrpyRuleWithJsHooksAndJsoupHelpers() {
        val drpyScript = """
            var rule = {
              title: 'DemoDrpy',
              host: '',
              class_name: '电影&剧集',
              class_url: '1&2',
              url: '/list/fyclass/fypage',
              推荐: `js:
                var doc = '<div class="box"><a class="item" href="/v/101"><span class="t">星际穿越</span></a><a class="item" href="/v/102"><span class="t">盗梦空间</span></a></div>';
                var items = pdfa(doc, '.box&&a.item');
                local.set('count', String(items.length));
                VODS = items.map(function(el) {
                  return {
                    vod_id: pdfh(el, 'a&&href'),
                    vod_name: pdfh(el, '.t&&Text') + '-' + CryptoJS.MD5('ok').toString().slice(0, 6)
                  };
                });
              `,
              一级: `js:
                VODS = [{ vod_id: 'cat_' + MY_CATE + '_' + MY_PAGE, vod_name: '分类项' + local.get('count') }];
              `,
              二级: `js:
                VOD = { vod_id: input, vod_name: '详情-' + base64Decode(base64Encode('测试')), vod_play_from: '默认', vod_play_url: '正片${'$'}https://cdn.example.com/1.m3u8' };
              `,
              搜索: `js:
                VODS = [{ vod_id: 's1', vod_name: '搜索:' + KEY }];
              `,
              lazy: `js:
                input = { parse: 0, url: input + '?sig=1' };
              `
            };
        """.trimIndent()

        val home = JsonParser.parseString(runtime.call("drpy_demo", drpyScript, "", "home", mapOf("filter" to true))).asJsonObject
        assertEquals(2, home.getAsJsonArray("class").size())
        assertEquals(2, home.getAsJsonArray("list").size())
        assertTrue(home.getAsJsonArray("list")[0].asJsonObject.get("vod_name").asString.startsWith("星际穿越-"))

        val cat = JsonParser.parseString(runtime.call("drpy_demo", drpyScript, "", "category", mapOf("tid" to "1", "pg" to "2"))).asJsonObject
        assertEquals("cat_1_2", cat.getAsJsonArray("list")[0].asJsonObject.get("vod_id").asString)
        assertEquals("分类项2", cat.getAsJsonArray("list")[0].asJsonObject.get("vod_name").asString)

        val detail = JsonParser.parseString(runtime.call("drpy_demo", drpyScript, "", "detail", mapOf("ids" to listOf("/v/101")))).asJsonObject
        assertEquals("详情-测试", detail.getAsJsonArray("list")[0].asJsonObject.get("vod_name").asString)

        val search = JsonParser.parseString(runtime.call("drpy_demo", drpyScript, "", "search", mapOf("key" to "科幻", "pg" to "1"))).asJsonObject
        assertEquals("搜索:科幻", search.getAsJsonArray("list")[0].asJsonObject.get("vod_name").asString)

        val play = JsonParser.parseString(runtime.call("drpy_demo", drpyScript, "", "player", mapOf("id" to "https://cdn.example.com/1.m3u8"))).asJsonObject
        assertEquals(0, play.get("parse").asInt)
        assertEquals("https://cdn.example.com/1.m3u8?sig=1", play.get("url").asString)
    }

    @Test
    fun executesCatVodEsModuleSpider() {
        val esmScript = """
            import _ from 'assets://js/lib/cat.js';
            let cfg = '';
            export default {
              async init(ext) { cfg = String(ext || ''); },
              async home(filter) {
                return { class: [{ type_id: 'movie', type_name: '电影-' + cfg }], list: [] };
              },
              async play(flag, id) {
                return { parse: 0, url: id, header: { 'X-Flag': flag } };
              }
            };
        """.trimIndent()

        val home = JsonParser.parseString(runtime.call("cat_esm", esmScript, "v1", "home", emptyMap())).asJsonObject
        assertEquals("电影-v1", home.getAsJsonArray("class")[0].asJsonObject.get("type_name").asString)

        val play = JsonParser.parseString(
            runtime.call("cat_esm", esmScript, "v1", "player", mapOf("flag" to "4K", "id" to "https://cdn.example.com/a.mp4"))
        ).asJsonObject
        assertEquals("4K", play.getAsJsonObject("header").get("X-Flag").asString)
    }

    @Test
    fun blocksSsrfFromInsideQuickJsSpider() {
        SafeHttp.allowPrivateNetForTest = false
        val evilScript = """
            export default {
              async home() {
                await req('http://127.0.0.1:17889/internal-secret');
                return { class: [] };
              }
            };
        """.trimIndent()

        var thrown: Throwable? = null
        try {
            runtime.call("ssrf_test", evilScript, "", "home", emptyMap())
        } catch (t: Throwable) {
            thrown = t
        }
        assertTrue("Expected SSRF request to fail", thrown != null)
        assertTrue(
            "Expected SSRF error message, got: ${thrown?.message}",
            thrown?.message.orEmpty().contains("SSRF", ignoreCase = true)
        )
    }
}
