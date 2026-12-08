package com.visionmpv.spiderbridge.runtime

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.function
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.visionmpv.spiderbridge.core.SafeHttp
import com.visionmpv.spiderbridge.core.SecurityGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.jsoup.Jsoup
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

/**
 * QuickJS-NG (Apache-2.0 quickjs-kt) runtime supporting both:
 * - CatVod ES Module / __jsEvalReturn JS spiders
 * - drpy / drpy2 `var rule = {...}` with dynamic `js:` hooks + Jsoup `pdfh`/`pdfa`/`pd`
 * Every outbound network call routes through SafeHttp (SSRF-hardened).
 */
class QuickJsRuntime {
    private val gson = Gson()
    private val localStore = ConcurrentHashMap<String, String>()

    fun call(
        siteKey: String,
        scriptCode: String,
        ext: String,
        method: String,
        args: Map<String, Any?>,
        timeoutMs: Long = 12_000L
    ): String = runBlocking(Dispatchers.IO) {
        withTimeout(timeoutMs) {
            val qjs = QuickJs.create(Dispatchers.IO)
            try {
                bindHostHelpers(qjs, siteKey)
                val isDrpy = Regex("(?:^|\\n)\\s*(?:var|let|const)\\s+rule\\s*=\\s*\\{").containsMatchIn(scriptCode) &&
                    !Regex("export\\s+default\\s+|function\\s+__jsEvalReturn").containsMatchIn(scriptCode)

                if (isDrpy) {
                    evalDrpy(qjs, scriptCode, ext, method, args)
                } else {
                    evalCatVod(qjs, scriptCode, ext, method, args)
                }
            } finally {
                qjs.close()
            }
        }
    }

    private fun bindHostHelpers(qjs: QuickJs, siteKey: String) {
        val prefix = "${siteKey.ifEmpty { "default" }}:"

        qjs.function("__host_md5") { a ->
            SecurityGuard.md5Bytes((a.firstOrNull()?.toString() ?: "").toByteArray(Charsets.UTF_8))
        }
        qjs.function("__host_sha256") { a ->
            SecurityGuard.sha256Hex(a.firstOrNull()?.toString() ?: "")
        }
        qjs.function("__host_b64_enc") { a ->
            SecurityGuard.encodeBase64((a.firstOrNull()?.toString() ?: "").toByteArray(Charsets.UTF_8))
        }
        qjs.function("__host_b64_dec") { a ->
            String(SecurityGuard.decodeBase64(a.firstOrNull()?.toString() ?: ""), Charsets.UTF_8)
        }
        qjs.function("__host_local_get") { a ->
            val k = a.firstOrNull()?.toString().orEmpty()
            localStore[prefix + k] ?: ""
        }
        qjs.function("__host_local_set") { a ->
            val k = a.getOrNull(0)?.toString().orEmpty()
            val v = a.getOrNull(1)?.toString().orEmpty()
            localStore[prefix + k] = v
            ""
        }
        qjs.function("__host_pdfh") { a ->
            pdfh(a.getOrNull(0)?.toString().orEmpty(), a.getOrNull(1)?.toString().orEmpty())
        }
        qjs.function("__host_pdfa") { a ->
            gson.toJson(pdfa(a.getOrNull(0)?.toString().orEmpty(), a.getOrNull(1)?.toString().orEmpty()))
        }
        qjs.function("__host_pd") { a ->
            pd(
                a.getOrNull(0)?.toString().orEmpty(),
                a.getOrNull(1)?.toString().orEmpty(),
                a.getOrNull(2)?.toString().orEmpty()
            )
        }
        qjs.asyncFunction("__host_req") { a ->
            val url = a.getOrNull(0)?.toString().orEmpty()
            val optsJson = a.getOrNull(1)?.toString().orEmpty()
            val opts = runCatching { JsonParser.parseString(optsJson).asJsonObject }.getOrNull() ?: JsonObject()
            val verb = if (opts.has("method")) opts.get("method").asString else "GET"
            val headers = mutableMapOf<String, String>()
            if (opts.has("headers") && opts.get("headers").isJsonObject) {
                for ((k, v) in opts.getAsJsonObject("headers").entrySet()) {
                    if (v.isJsonPrimitive) headers[k] = v.asString
                }
            }
            val body = when {
                opts.has("body") && !opts.get("body").isJsonNull -> opts.get("body").let { if (it.isJsonPrimitive) it.asString else it.toString() }
                opts.has("data") && !opts.get("data").isJsonNull -> opts.get("data").let { if (it.isJsonPrimitive) it.asString else it.toString() }
                else -> null
            }
            val res = SafeHttp.fetch(url, method = verb, headers = headers, body = body)
            gson.toJson(mapOf("code" to res.code, "headers" to res.headers, "content" to res.text))
        }
    }

    private suspend fun injectPrelude(qjs: QuickJs) {
        qjs.evaluate<Any?>(
            """
            globalThis.console = { log: function(){}, warn: function(){}, error: function(){} };
            globalThis.md5X = function(s) { return __host_md5(String(s ?? '')); };
            globalThis.sha256X = function(s) { return __host_sha256(String(s ?? '')); };
            globalThis.base64Encode = function(s) { return __host_b64_enc(String(s ?? '')); };
            globalThis.base64Decode = function(s) { return __host_b64_dec(String(s ?? '')); };
            globalThis.local = {
              get: function(k, k2) { return __host_local_get(k2 !== undefined ? (k + ':' + k2) : String(k)); },
              set: function(k, v, v2) { return v2 !== undefined ? __host_local_set(k + ':' + v, String(v2)) : __host_local_set(String(k), String(v ?? '')); }
            };
            globalThis.pdfh = function(html, rule) { return __host_pdfh(String(html ?? ''), String(rule ?? '')); };
            globalThis.pdfa = function(html, rule) { return JSON.parse(__host_pdfa(String(html ?? ''), String(rule ?? ''))); };
            globalThis.pd = function(html, rule, base) { return __host_pd(String(html ?? ''), String(rule ?? ''), String(base ?? '')); };
            globalThis.req = async function(url, opts) {
              const raw = await __host_req(String(url), JSON.stringify(opts || {}));
              return JSON.parse(raw);
            };
            globalThis.request = async function(url, opts) {
              const r = await req(url, opts);
              return r.content || '';
            };
            globalThis.CryptoJS = {
              MD5: function(s) { const h = md5X(s); return { toString: function(){ return h; } }; },
              SHA256: function(s) { const h = sha256X(s); return { toString: function(){ return h; } }; }
            };
            """.trimIndent()
        )
    }

    private fun transformCatVod(code: String): String {
        var s = code.removePrefix("\uFEFF")
        s = s.replace(Regex("^\\s*import\\s+[\\s\\S]*?from\\s+['\"][^'\"]+['\"]\\s*;?", RegexOption.MULTILINE), "")
        s = s.replace(Regex("\\bexport\\s+default\\s+"), "globalThis.__vision_export_default = ")
        s = s.replace(Regex("\\bexport\\s+(async\\s+)?function\\s+"), "$1function ")
        s = s.replace(Regex("\\bexport\\s+(const|let|var)\\s+"), "$1 ")
        return s
    }

    private suspend fun evalCatVod(
        qjs: QuickJs,
        scriptCode: String,
        ext: String,
        method: String,
        args: Map<String, Any?>
    ): String {
        injectPrelude(qjs)
        val transformed = transformCatVod(scriptCode)
        val extLit = gson.toJson(ext)
        val methodLit = gson.toJson(method)
        val argsLit = gson.toJson(args)

        val resultBox = arrayOfNulls<String>(2) // [0]=resolved, [1]=rejected
        qjs.function("__host_done") { a ->
            resultBox[0] = a.firstOrNull()?.toString() ?: "{}"
            ""
        }
        qjs.function("__host_fail") { a ->
            resultBox[1] = a.firstOrNull()?.toString() ?: "JS spider error"
            ""
        }

        val driver = """
            $transformed
            (async function() {
              try {
                let sp = null;
                if (typeof __jsEvalReturn === 'function') sp = __jsEvalReturn();
                else if (globalThis.__vision_export_default) {
                  const d = globalThis.__vision_export_default;
                  sp = typeof d === 'function' ? new d() : d;
                }
                if (!sp) throw new Error('JS spider did not export a valid spider object');
                if (typeof sp.init === 'function') await sp.init($extLit);
                const method = $methodLit;
                const args = $argsLit;
                let out;
                if (method === 'home') {
                  const fn = sp.home || sp.homeContent;
                  out = typeof fn === 'function' ? await fn.call(sp, args.filter !== false) : { class: [] };
                } else if (method === 'category') {
                  const fn = sp.category || sp.categoryContent;
                  out = typeof fn === 'function' ? await fn.call(sp, String(args.tid || ''), String(args.pg || '1'), Boolean(args.filter), args.extend || {}) : { list: [] };
                } else if (method === 'detail') {
                  const fn = sp.detail || sp.detailContent;
                  const ids = Array.isArray(args.ids) ? args.ids : [String(args.ids || '')];
                  out = typeof fn === 'function' ? await fn.call(sp, fn === sp.detailContent ? ids : ids[0]) : { list: [] };
                } else if (method === 'search') {
                  const fn = sp.search || sp.searchContent;
                  out = typeof fn === 'function' ? await fn.call(sp, String(args.key || ''), Boolean(args.quick), String(args.pg || '1')) : { list: [] };
                } else if (method === 'player') {
                  const fn = sp.play || sp.playerContent;
                  out = typeof fn === 'function' ? await fn.call(sp, String(args.flag || ''), String(args.id || ''), args.vipFlags || []) : { parse: 0, url: String(args.id || '') };
                } else {
                  out = {};
                }
                __host_done(typeof out === 'string' ? out : JSON.stringify(out ?? {}));
              } catch (e) {
                __host_fail(String((e && e.message) || e || 'JS spider error'));
              }
            })();
        """.trimIndent()
        qjs.evaluate<Any?>(driver)
        resultBox[1]?.let { throw IllegalStateException(it) }
        return resultBox[0] ?: "{}"
    }

    private suspend fun evalDrpy(
        qjs: QuickJs,
        scriptCode: String,
        ext: String,
        method: String,
        args: Map<String, Any?>
    ): String {
        injectPrelude(qjs)
        val extLit = gson.toJson(ext)
        val methodLit = gson.toJson(method)
        val argsLit = gson.toJson(args)

        val resultBox = arrayOfNulls<String>(2)
        qjs.function("__host_done") { a ->
            resultBox[0] = a.firstOrNull()?.toString() ?: "{}"
            ""
        }
        qjs.function("__host_fail") { a ->
            resultBox[1] = a.firstOrNull()?.toString() ?: "drpy spider error"
            ""
        }

        val driver = """
            $scriptCode
            (async function() {
              try {
                if (typeof rule !== 'object' || !rule) throw new Error('drpy script missing var rule');
                async function runHook(code, vars) {
                  const body = String(code).replace(/^js:\s*/i, '');
                  const fn = new Function(
                    'HOST','MY_URL','MY_CATE','MY_PAGE','KEY','input','html','rule','VODS','VOD',
                    'return (async () => {\n' + body + '\nreturn { VODS, VOD, input };\n})();'
                  );
                  return await fn(
                    rule.host || '',
                    vars.MY_URL || rule.host || '',
                    vars.MY_CATE || '',
                    vars.MY_PAGE || 1,
                    vars.KEY || '',
                    vars.input || '',
                    vars.html || '',
                    rule,
                    [],
                    {}
                  );
                }
                function isHttp(u) { return /^https?:\/\//i.test(String(u || '')); }
                if (typeof rule.预处理 === 'string' && rule.预处理.trim()) {
                  await runHook(rule.预处理, { input: $extLit });
                }
                const method = $methodLit;
                const args = $argsLit;
                let resStr = '{}';
                if (method === 'home') {
                  const names = String(rule.class_name || '').split('&').map(s => s.trim()).filter(Boolean);
                  const urls = String(rule.class_url || '').split('&').map(s => s.trim()).filter(Boolean);
                  const classes = names.map((n, i) => ({ type_id: urls[i] || String(i + 1), type_name: n }));
                  let list = [];
                  if (typeof rule.推荐 === 'string' && rule.推荐.trim().toLowerCase().startsWith('js:')) {
                    const u = rule.host ? (rule.homeUrl ? (rule.host.replace(/\/+$/,'') + '/' + rule.homeUrl.replace(/^\/+/,'')) : rule.host) : '';
                    const html = isHttp(u) ? await request(u, { headers: rule.headers }) : '';
                    const out = await runHook(rule.推荐, { MY_URL: u, input: u, html });
                    if (Array.isArray(out.VODS)) list = out.VODS;
                  }
                  resStr = JSON.stringify({ class: classes, list });
                } else if (method === 'category') {
                  const tid = String(args.tid || '');
                  const pg = String(args.pg || '1');
                  let u = String(rule.url || '').replace(/fyclass/g, encodeURIComponent(tid)).replace(/fypage/g, encodeURIComponent(pg));
                  if (u && !isHttp(u) && rule.host) u = rule.host.replace(/\/+$/, '') + '/' + u.replace(/^\/+/, '');
                  if (typeof rule.一级 === 'string' && rule.一级.trim().toLowerCase().startsWith('js:')) {
                    const html = isHttp(u) ? await request(u, { headers: rule.headers }) : '';
                    const out = await runHook(rule.一级, { MY_URL: u, MY_CATE: tid, MY_PAGE: Number(pg) || 1, input: u, html });
                    resStr = JSON.stringify({ page: Number(pg) || 1, list: Array.isArray(out.VODS) ? out.VODS : [] });
                  } else {
                    resStr = JSON.stringify({ page: Number(pg) || 1, list: [] });
                  }
                } else if (method === 'detail') {
                  const id = Array.isArray(args.ids) ? String(args.ids[0] || '') : String(args.ids || '');
                  const u = isHttp(id) ? id : (rule.host ? rule.host.replace(/\/+$/, '') + '/' + id.replace(/^\/+/, '') : id);
                  if (typeof rule.二级 === 'string' && rule.二级.trim().toLowerCase().startsWith('js:')) {
                    const html = isHttp(u) ? await request(u, { headers: rule.headers }) : '';
                    const out = await runHook(rule.二级, { MY_URL: u, input: u, html });
                    resStr = JSON.stringify({ list: [out.VOD && Object.keys(out.VOD).length ? out.VOD : { vod_id: id, vod_name: id }] });
                  } else {
                    resStr = JSON.stringify({ list: [{ vod_id: id, vod_name: id, vod_play_from: '默认', vod_play_url: '正片$' + u }] });
                  }
                } else if (method === 'search') {
                  const key = String(args.key || '');
                  const pg = String(args.pg || '1');
                  const rawS = rule.搜索 === '*' ? rule.一级 : rule.搜索;
                  if (typeof rawS === 'string' && rawS.trim().toLowerCase().startsWith('js:')) {
                    const out = await runHook(rawS, { KEY: key, MY_PAGE: Number(pg) || 1, input: key, html: '' });
                    resStr = JSON.stringify({ page: Number(pg) || 1, list: Array.isArray(out.VODS) ? out.VODS : [] });
                  } else {
                    resStr = JSON.stringify({ page: Number(pg) || 1, list: [] });
                  }
                } else if (method === 'player') {
                  const id = String(args.id || '');
                  if (typeof rule.lazy === 'string' && rule.lazy.trim().toLowerCase().startsWith('js:')) {
                    const out = await runHook(rule.lazy, { input: id, MY_URL: id });
                    resStr = (out.input && typeof out.input === 'object')
                      ? JSON.stringify(out.input)
                      : JSON.stringify({ parse: 0, url: String(out.input || id) });
                  } else {
                    resStr = JSON.stringify({ parse: rule.play_parse ? 1 : 0, url: id });
                  }
                }
                __host_done(resStr);
              } catch (e) {
                __host_fail(String((e && e.message) || e || 'drpy spider error'));
              }
            })();
        """.trimIndent()
        qjs.evaluate<Any?>(driver)
        resultBox[1]?.let { throw IllegalStateException(it) }
        return resultBox[0] ?: "{}"
    }

    companion object {
        fun pdfh(html: String, rule: String): String {
            if (html.isBlank() || rule.isBlank()) return ""
            val doc = Jsoup.parse(html)
            for (alt in rule.split("||")) {
                val res = evalCssChain(doc, alt.trim())
                if (res.isNotEmpty()) return res
            }
            return ""
        }

        private fun evalCssChain(doc: org.jsoup.nodes.Document, expr: String): String {
            if (expr.isEmpty()) return ""
            val parts = expr.split("&&").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isEmpty()) return ""
            val attr = if (parts.size > 1) parts.last() else "Text"
            val sels = if (parts.size > 1) parts.dropLast(1) else parts

            var elements = doc.select(":root")
            for (rawSel in sels) {
                val eqMatch = Regex("^(.*):eq\\((-?\\d+)\\)$").find(rawSel)
                elements = if (eqMatch != null) {
                    val base = eqMatch.groupValues[1].trim().ifEmpty { "*" }
                    val idx = eqMatch.groupValues[2].toInt()
                    val found = elements.select(base)
                    val resolvedIdx = if (idx < 0) found.size + idx else idx
                    if (resolvedIdx in 0 until found.size) org.jsoup.select.Elements(found[resolvedIdx]) else org.jsoup.select.Elements()
                } else {
                    elements.select(rawSel)
                }
                if (elements.isEmpty()) return ""
            }
            val first = elements.first() ?: return ""
            return when (attr) {
                "Text" -> first.text().trim()
                "Html" -> first.html()
                else -> first.attr(attr).trim()
            }
        }

        fun pdfa(html: String, rule: String): List<String> {
            if (html.isBlank() || rule.isBlank()) return emptyList()
            val doc = Jsoup.parse(html)
            val parts = rule.split("&&").map { it.trim() }.filter { it.isNotEmpty() }
            var elements = doc.select(":root")
            for (sel in parts) {
                elements = elements.select(sel)
            }
            return elements.map { it.outerHtml() }
        }

        fun pd(html: String, rule: String, baseUrl: String): String {
            val v = pdfh(html, rule)
            if (v.isEmpty() || baseUrl.isBlank() || v.startsWith("http://", true) || v.startsWith("https://", true)) {
                return v
            }
            return try {
                URI.create(baseUrl).resolve(v).toString()
            } catch (_: Throwable) {
                v
            }
        }
    }
}
