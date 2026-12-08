import vm from 'node:vm';
import crypto from 'node:crypto';
import * as cheerio from 'cheerio';
import CryptoJS from 'crypto-js';
import iconv from 'iconv-lite';
import { safeFetch } from '../security.mjs';

const DEFAULT_TIMEOUT_MS = 10_000;

function parseCssChain(html, rule) {
  if (!html || !rule) return '';
  const $ = typeof html === 'string' ? cheerio.load(html) : html;
  const alts = String(rule).split('||');
  for (const alt of alts) {
    const val = evalSingleCssChain($, alt.trim());
    if (val) return val;
  }
  return '';
}

function evalSingleCssChain($, expr) {
  if (!expr) return '';
  const parts = expr.split('&&').map((p) => p.trim()).filter(Boolean);
  if (!parts.length) return '';

  const attrPart = parts.length > 1 ? parts[parts.length - 1] : 'Text';
  const selectorParts = parts.length > 1 ? parts.slice(0, -1) : parts;

  let cur = $.root();
  for (const rawSel of selectorParts) {
    const eqMatch = rawSel.match(/^(.*):eq\((-?\d+)\)$/);
    if (eqMatch) {
      const base = eqMatch[1].trim() || '*';
      const idx = Number(eqMatch[2]);
      cur = cur.find(base).eq(idx);
    } else {
      cur = cur.find(rawSel);
    }
    if (!cur.length) return '';
  }

  const first = cur.first();
  if (!first.length) return '';
  if (attrPart === 'Text') return first.text().trim();
  if (attrPart === 'Html') return first.html() || '';
  return (first.attr(attrPart) || '').trim();
}

export function pdfh(html, rule) {
  return parseCssChain(html, rule);
}

export function pdfa(html, rule) {
  if (!html || !rule) return [];
  const $ = cheerio.load(html);
  const parts = String(rule).split('&&').map((p) => p.trim()).filter(Boolean);
  let cur = $.root();
  for (const sel of parts) {
    const eqMatch = sel.match(/^(.*):eq\((-?\d+)\)$/);
    if (eqMatch) {
      cur = cur.find(eqMatch[1].trim() || '*').eq(Number(eqMatch[2]));
    } else {
      cur = cur.find(sel);
    }
  }
  const out = [];
  cur.each((_, el) => {
    out.push($.html(el));
  });
  return out;
}

export function pd(html, rule, baseUrl = '') {
  const val = pdfh(html, rule);
  if (!val) return '';
  if (/^https?:\/\//i.test(val) || !baseUrl) return val;
  try {
    return new URL(val, baseUrl).toString();
  } catch {
    return val;
  }
}

function createSpiderSandbox({ siteKey, allowPrivate = false, localStore }) {
  const storePrefix = `${siteKey || 'default'}:`;

  async function req(url, options = {}) {
    const method = String(options.method || 'GET').toUpperCase();
    const headers = { ...(options.headers || {}) };
    let body = options.body ?? options.data;
    if (body && typeof body === 'object' && !(body instanceof Uint8Array)) {
      if (options.postType === 'form') {
        body = new URLSearchParams(body).toString();
        headers['Content-Type'] = headers['Content-Type'] || 'application/x-www-form-urlencoded';
      } else {
        body = JSON.stringify(body);
        headers['Content-Type'] = headers['Content-Type'] || 'application/json; charset=utf-8';
      }
    }
    const resp = await safeFetch(url, {
      method,
      headers,
      body,
      timeoutMs: Number(options.timeout) || DEFAULT_TIMEOUT_MS,
      allowPrivate,
    });
    let content = resp.text;
    if (options.buffer === 2) {
      content = resp.buffer.toString('base64');
    } else if (options.encoding && options.encoding.toLowerCase() !== 'utf-8' && options.encoding.toLowerCase() !== 'utf8') {
      try {
        content = iconv.decode(resp.buffer, options.encoding);
      } catch {}
    }
    return {
      code: resp.status,
      headers: resp.headers,
      content,
    };
  }

  const local = {
    get(key, k2) {
      const fullKey = k2 !== undefined ? `${key}:${k2}` : `${storePrefix}${key}`;
      return localStore.get(fullKey) ?? '';
    },
    set(key, val, v2) {
      if (v2 !== undefined) {
        localStore.set(`${key}:${val}`, String(v2));
      } else {
        localStore.set(`${storePrefix}${key}`, String(val ?? ''));
      }
    },
    delete(key, k2) {
      const fullKey = k2 !== undefined ? `${key}:${k2}` : `${storePrefix}${key}`;
      localStore.delete(fullKey);
    },
  };

  const sandbox = {
    console: {
      log: (...a) => console.error(`[js/${siteKey}]`, ...a),
      warn: (...a) => console.error(`[js/${siteKey}]`, ...a),
      error: (...a) => console.error(`[js/${siteKey}]`, ...a),
    },
    URL,
    URLSearchParams,
    TextEncoder,
    TextDecoder,
    atob: (s) => Buffer.from(String(s), 'base64').toString('binary'),
    btoa: (s) => Buffer.from(String(s), 'binary').toString('base64'),
    base64Encode: (s) => Buffer.from(String(s), 'utf8').toString('base64'),
    base64Decode: (s) => Buffer.from(String(s), 'base64').toString('utf8'),
    md5X: (s) => crypto.createHash('md5').update(String(s)).digest('hex'),
    sha256X: (s) => crypto.createHash('sha256').update(String(s)).digest('hex'),
    CryptoJS,
    cheerio,
    req,
    request: async (url, opts) => (await req(url, opts)).content,
    fetch: async (url, opts) => {
      const r = await req(url, opts);
      return {
        status: r.code,
        ok: r.code >= 200 && r.code < 300,
        headers: r.headers,
        text: async () => r.content,
        json: async () => JSON.parse(r.content),
      };
    },
    pdfh,
    pdfa,
    pd,
    local,
    JSON,
    Math,
    Date,
    RegExp,
    Array,
    Object,
    Map,
    Set,
    Promise,
    Error,
    TypeError,
    encodeURIComponent,
    decodeURIComponent,
    encodeURI,
    decodeURI,
    parseInt,
    parseFloat,
    isNaN,
    isFinite,
    setTimeout: undefined,
    setInterval: undefined,
  };

  sandbox.globalThis = sandbox;
  return vm.createContext(sandbox);
}

/**
 * Strips common ESM import/export wrappers so CatVod JS spiders can run safely
 * inside a sandboxed vm.Context with zero filesystem or host module access.
 */
function transformCatVodSource(code) {
  let src = String(code || '').replace(/^\uFEFF/, '');
  // Replace `import ... from '...'` with sandbox-bound shims
  src = src.replace(/^\s*import\s+[\s\S]*?from\s+['"][^'"]+['"]\s*;?/gm, '');
  // Support `export function __jsEvalReturn()` or `export default ...`
  src = src.replace(/\bexport\s+default\s+/g, 'globalThis.__vision_export_default = ');
  src = src.replace(/\bexport\s+(async\s+)?function\s+/g, '$1function ');
  src = src.replace(/\bexport\s+(const|let|var)\s+/g, '$1 ');
  return src;
}

function normalizeReturn(val) {
  if (typeof val === 'string') {
    const trimmed = val.trim();
    if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
      try {
        return JSON.parse(trimmed);
      } catch {
        return val;
      }
    }
    return val;
  }
  return val ?? {};
}

export class JsSpiderRunner {
  constructor() {
    this.instances = new Map();
    this.localStore = new Map();
  }

  async _getInstance(siteKey, scriptCode, ext, { allowPrivate = false } = {}) {
    const hash = crypto.createHash('sha256').update(`${siteKey}\0${scriptCode}\0${ext || ''}`).digest('hex');
    if (this.instances.has(hash)) {
      return this.instances.get(hash);
    }

    const ctx = createSpiderSandbox({ siteKey, allowPrivate, localStore: this.localStore });
    const isDrpyRule = /(?:^|\n)\s*(?:var|let|const)\s+rule\s*=\s*\{/.test(scriptCode)
      && !/export\s+default\s+|function\s+__jsEvalReturn/.test(scriptCode);

    let instance;
    if (isDrpyRule) {
      instance = await this._initDrpyRule(ctx, scriptCode, ext);
    } else {
      instance = await this._initCatVodSpider(ctx, scriptCode, ext);
    }

    // Bounded LRU cache (max 64 JS spider instances)
    if (this.instances.size >= 64) {
      const oldest = this.instances.keys().next().value;
      this.instances.delete(oldest);
    }
    this.instances.set(hash, instance);
    return instance;
  }

  async _initCatVodSpider(ctx, scriptCode, ext) {
    const transformed = transformCatVodSource(scriptCode);
    const wrapped = `${transformed}\n;(function(){
      if (typeof __jsEvalReturn === 'function') return __jsEvalReturn();
      if (globalThis.__vision_export_default) {
        const d = globalThis.__vision_export_default;
        return typeof d === 'function' ? new d() : d;
      }
      if (typeof spider !== 'undefined') return spider;
      return null;
    })()`;

    const spiderObj = vm.runInContext(wrapped, ctx, { timeout: DEFAULT_TIMEOUT_MS, filename: 'catvod-spider.js' });
    if (!spiderObj || typeof spiderObj !== 'object') {
      throw new Error('JS spider did not export a valid spider object or __jsEvalReturn()');
    }
    if (typeof spiderObj.init === 'function') {
      await Promise.resolve(spiderObj.init(ext ?? ''));
    }
    return { kind: 'catvod', spider: spiderObj, ctx };
  }

  async _initDrpyRule(ctx, scriptCode, ext) {
    vm.runInContext(`${scriptCode}\nglobalThis.__vision_rule = typeof rule !== 'undefined' ? rule : null;`, ctx, {
      timeout: DEFAULT_TIMEOUT_MS,
      filename: 'drpy-rule.js',
    });
    const rule = ctx.__vision_rule;
    if (!rule || typeof rule !== 'object') {
      throw new Error('drpy script did not define `var rule = {...}`');
    }

    const evalHook = async (hookCode, hookVars = {}) => {
      const body = String(hookCode).replace(/^js:\s*/i, '');
      const fn = vm.runInContext(
        `(async function(HOST, MY_URL, MY_CATE, MY_PAGE, KEY, input, html, VODS, VOD, TABS, LISTS, rule) {\n${body}\nreturn { VODS, VOD, input, TABS, LISTS };\n})`,
        ctx,
        { timeout: DEFAULT_TIMEOUT_MS, filename: 'drpy-hook.js' }
      );
      return await fn(
        rule.host || '',
        hookVars.MY_URL || rule.host || '',
        hookVars.MY_CATE || '',
        hookVars.MY_PAGE || 1,
        hookVars.KEY || '',
        hookVars.input || '',
        hookVars.html || '',
        [],
        {},
        [],
        [],
        rule
      );
    };

    if (typeof rule.预处理 === 'string' && rule.预处理.trim()) {
      await evalHook(rule.预处理, { input: ext || '' });
    }

    const buildClasses = () => {
      const names = String(rule.class_name || '').split('&').map((s) => s.trim()).filter(Boolean);
      const urls = String(rule.class_url || '').split('&').map((s) => s.trim()).filter(Boolean);
      return names.map((name, i) => ({ type_id: urls[i] ?? String(i + 1), type_name: name }));
    };

    const spider = {
      async home(filter) {
        const classes = buildClasses();
        if (typeof rule.推荐 === 'string' && rule.推荐.trim().toLowerCase().startsWith('js:')) {
          const url = rule.homeUrl && rule.host ? new URL(rule.homeUrl, rule.host).toString() : (rule.host || '');
          const html = /^https?:\/\//i.test(url) ? await ctx.request(url, { headers: rule.headers }) : '';
          const out = await evalHook(rule.推荐, { MY_URL: url, input: url, html });
          return { class: classes, list: Array.isArray(out.VODS) ? out.VODS : [] };
        }
        return { class: classes, list: [] };
      },
      async category(tid, pg, filter, extend) {
        let targetUrl = String(rule.url || '')
          .replace(/fyclass/g, encodeURIComponent(tid))
          .replace(/fypage/g, encodeURIComponent(pg));
        if (targetUrl && !/^https?:\/\//i.test(targetUrl) && rule.host) {
          targetUrl = new URL(targetUrl, rule.host).toString();
        }
        const rawOne = rule.一级;
        if (typeof rawOne === 'string' && rawOne.trim().toLowerCase().startsWith('js:')) {
          const html = /^https?:\/\//i.test(targetUrl) ? await ctx.request(targetUrl, { headers: rule.headers }) : '';
          const out = await evalHook(rawOne, { MY_URL: targetUrl, MY_CATE: tid, MY_PAGE: Number(pg) || 1, input: targetUrl, html });
          return { page: Number(pg) || 1, list: Array.isArray(out.VODS) ? out.VODS : [] };
        }
        if (typeof rawOne === 'string' && rawOne.includes(';') && targetUrl) {
          const html = await ctx.request(targetUrl, { headers: rule.headers });
          const [listSel, titleSel, picSel, remSel, linkSel] = rawOne.split(';');
          const items = pdfa(html, listSel).map((frag) => ({
            vod_id: pd(frag, linkSel, rule.host),
            vod_name: pdfh(frag, titleSel),
            vod_pic: pd(frag, picSel, rule.host),
            vod_remarks: pdfh(frag, remSel),
          })).filter((x) => x.vod_id && x.vod_name);
          return { page: Number(pg) || 1, list: items };
        }
        return { page: Number(pg) || 1, list: [] };
      },
      async detail(id) {
        const targetUrl = /^https?:\/\//i.test(id) ? id : (rule.host ? new URL(id, rule.host).toString() : id);
        const rawTwo = rule.二级;
        if (typeof rawTwo === 'string' && rawTwo.trim().toLowerCase().startsWith('js:')) {
          const html = /^https?:\/\//i.test(targetUrl) ? await ctx.request(targetUrl, { headers: rule.headers }) : '';
          const out = await evalHook(rawTwo, { MY_URL: targetUrl, input: targetUrl, html });
          const vod = out.VOD && Object.keys(out.VOD).length ? out.VOD : { vod_id: id, vod_name: id };
          return { list: [vod] };
        }
        return { list: [{ vod_id: id, vod_name: id, vod_play_from: '默认', vod_play_url: `正片$${targetUrl}` }] };
      },
      async search(wd, quick, pg) {
        let targetUrl = String(rule.searchUrl || '')
          .replace(/\*\*/g, encodeURIComponent(wd))
          .replace(/fypage/g, encodeURIComponent(pg || '1'));
        if (targetUrl && !/^https?:\/\//i.test(targetUrl) && rule.host) {
          targetUrl = new URL(targetUrl, rule.host).toString();
        }
        const rawSearch = rule.搜索 === '*' ? rule.一级 : rule.搜索;
        if (typeof rawSearch === 'string' && rawSearch.trim().toLowerCase().startsWith('js:')) {
          const html = /^https?:\/\//i.test(targetUrl) ? await ctx.request(targetUrl, { headers: rule.headers }) : '';
          const out = await evalHook(rawSearch, { MY_URL: targetUrl, KEY: wd, MY_PAGE: Number(pg) || 1, input: targetUrl, html });
          return { page: Number(pg) || 1, list: Array.isArray(out.VODS) ? out.VODS : [] };
        }
        return { page: Number(pg) || 1, list: [] };
      },
      async play(flag, id) {
        if (typeof rule.lazy === 'string' && rule.lazy.trim().toLowerCase().startsWith('js:')) {
          const out = await evalHook(rule.lazy, { input: id, MY_URL: id });
          if (out.input && typeof out.input === 'object') return out.input;
          return { parse: 0, url: String(out.input || id) };
        }
        return { parse: rule.play_parse ? 1 : 0, url: id };
      },
    };
    return { kind: 'drpy', spider, ctx };
  }

  async call(siteKey, scriptCode, ext, method, args = {}, opts = {}) {
    const inst = await this._getInstance(siteKey, scriptCode, ext, opts);
    const sp = inst.spider;

    const invoke = async () => {
      switch (method) {
        case 'home': {
          const fn = sp.home || sp.homeContent;
          const home = typeof fn === 'function' ? normalizeReturn(await fn.call(sp, Boolean(args.filter ?? true))) : { class: [] };
          const hvFn = sp.homeVod || sp.homeVideoContent;
          if (typeof hvFn === 'function' && (!home.list || !home.list.length)) {
            try {
              const hv = normalizeReturn(await hvFn.call(sp));
              if (hv && Array.isArray(hv.list) && hv.list.length) {
                home.list = hv.list;
              }
            } catch {}
          }
          return home;
        }
        case 'category': {
          const fn = sp.category || sp.categoryContent;
          if (typeof fn !== 'function') return { list: [] };
          return normalizeReturn(await fn.call(sp, String(args.tid || ''), String(args.pg || '1'), Boolean(args.filter), args.extend || {}));
        }
        case 'detail': {
          const fn = sp.detail || sp.detailContent;
          if (typeof fn !== 'function') return { list: [] };
          const ids = Array.isArray(args.ids) ? args.ids : [String(args.ids || '')];
          // CatVod JS uses detail(id) (string) while some spiders expect detailContent(ids[])
          const arg = fn === sp.detailContent ? ids : ids[0];
          return normalizeReturn(await fn.call(sp, arg));
        }
        case 'search': {
          const fn = sp.search || sp.searchContent;
          if (typeof fn !== 'function') return { list: [] };
          return normalizeReturn(await fn.call(sp, String(args.key || ''), Boolean(args.quick), String(args.pg || '1')));
        }
        case 'player': {
          const fn = sp.play || sp.playerContent;
          if (typeof fn !== 'function') return { parse: 0, url: String(args.id || '') };
          return normalizeReturn(await fn.call(sp, String(args.flag || ''), String(args.id || ''), args.vipFlags || []));
        }
        case 'proxy': {
          const fn = sp.proxy;
          if (typeof fn !== 'function') return null;
          return await fn.call(sp, args.params || {});
        }
        default:
          throw new Error(`Unsupported JS spider method: ${method}`);
      }
    };

    const timeoutMs = Number(opts.timeoutMs) || DEFAULT_TIMEOUT_MS;
    let timer;
    try {
      return await Promise.race([
        invoke(),
        new Promise((_, reject) => {
          timer = setTimeout(() => reject(new Error(`JS spider call timed out after ${timeoutMs}ms`)), timeoutMs);
        }),
      ]);
    } finally {
      clearTimeout(timer);
    }
  }
}
