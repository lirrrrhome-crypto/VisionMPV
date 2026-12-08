import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { safeFetch } from './security.mjs';
import { parseTVBoxConfig, splitUrlAndKey } from './tvbox-decoder.mjs';

export function detectSiteRuntime(site) {
  const api = String(site.api || '').trim();
  const lower = api.toLowerCase().split('?')[0];
  if (site.type === 4) return 't4_passthrough';
  if (site.type === 0 || site.type === 1) return 'cms_passthrough';
  if (lower.endsWith('.py') || api.includes('.py?')) return 'python';
  if (lower.endsWith('.js') || lower.endsWith('.mjs') || api.includes('.js?')) return 'js';
  if (api.startsWith('csp_')) return 'jar';
  return 'unknown';
}

export class SpiderManager {
  constructor({ store, cacheDir, jsRunner, pyBridge, jvmBridge, allowPrivateNet = false }) {
    this.store = store;
    this.cacheDir = path.resolve(cacheDir);
    this.jsRunner = jsRunner;
    this.pyBridge = pyBridge;
    this.jvmBridge = jvmBridge;
    this.allowPrivateNet = allowPrivateNet;
    fs.mkdirSync(path.join(this.cacheDir, 'jars'), { recursive: true });
    fs.mkdirSync(path.join(this.cacheDir, 'scripts'), { recursive: true });
  }

  runtimeStatus() {
    return {
      js: { available: true, running: true, engine: 'node-vm+cheerio+crypto-js' },
      python: this.pyBridge.status(),
      jvm: this.jvmBridge.status(),
    };
  }

  async _resolveLocalOrRemoteFile(rawSpec, subDir, extFallback = '') {
    const spec = String(rawSpec || '').trim();
    if (!spec) throw new Error('Resource path/URL is empty');

    const [cleanRef, expectedMd5Raw] = spec.split(';md5;');
    const expectedMd5 = (expectedMd5Raw || '').trim().toLowerCase();

    if (/^https?:\/\//i.test(cleanRef)) {
      const hash = crypto.createHash('sha256').update(cleanRef).digest('hex').slice(0, 24);
      const urlExt = path.extname(new URL(cleanRef).pathname) || extFallback;
      const target = path.join(this.cacheDir, subDir, `${hash}${urlExt}`);

      if (fs.existsSync(target)) {
        if (!expectedMd5 || md5File(target) === expectedMd5) {
          return target;
        }
      }
      const resp = await safeFetch(cleanRef, {
        maxBytes: 32 * 1024 * 1024,
        allowPrivate: this.allowPrivateNet,
      });
      if (!resp.ok) {
        throw new Error(`Failed to fetch ${cleanRef}: HTTP ${resp.status}`);
      }
      if (expectedMd5) {
        const actual = crypto.createHash('md5').update(resp.buffer).digest('hex').toLowerCase();
        if (actual !== expectedMd5) {
          throw new Error(`MD5 checksum mismatch for ${cleanRef}: expected ${expectedMd5}, got ${actual}`);
        }
      }
      fs.writeFileSync(target, resp.buffer);
      return target;
    }

    const localPath = cleanRef.startsWith('file://')
      ? new URL(cleanRef).pathname
      : cleanRef;
    const resolved = path.resolve(localPath);
    if (!fs.existsSync(resolved)) {
      throw new Error(`Local file not found: ${resolved}`);
    }
    if (expectedMd5 && md5File(resolved) !== expectedMd5) {
      throw new Error(`MD5 checksum mismatch for local file: ${resolved}`);
    }
    return resolved;
  }

  async inspectJar(jarSpec) {
    const localJar = await this._resolveLocalOrRemoteFile(jarSpec, 'jars', '.jar');
    return await this.jvmBridge.inspectJar(localJar);
  }

  async importSubscription({ url = '', content = '', name = '' }) {
    let rawBuf;
    let baseUrl = '';
    let ecbKey = '';

    if (url && !content) {
      const parsed = splitUrlAndKey(url);
      baseUrl = parsed.url;
      ecbKey = parsed.key;
      if (/^https?:\/\//i.test(baseUrl)) {
        const resp = await safeFetch(baseUrl, { allowPrivate: this.allowPrivateNet });
        if (!resp.ok) throw new Error(`拉取订阅失败：HTTP ${resp.status}`);
        rawBuf = resp.buffer;
      } else {
        const p = baseUrl.startsWith('file://') ? new URL(baseUrl).pathname : baseUrl;
        rawBuf = fs.readFileSync(path.resolve(p));
      }
    } else if (content) {
      rawBuf = Buffer.from(content, 'utf8');
      baseUrl = url || '';
    } else {
      throw new Error('请提供订阅 URL 或配置文本内容');
    }

    const parsed = parseTVBoxConfig(rawBuf, baseUrl, ecbKey);
    if (parsed.kind === 'storehouse' || parsed.kind === 'multirepo') {
      return {
        kind: parsed.kind,
        method: parsed.method,
        repos: parsed.repos,
        importedCount: 0,
        warnings: ['检测到多仓清单，请从 repos 中选择一个具体子仓导入'],
      };
    }

    const jarDiagnostics = new Map();
    const warnings = [];
    const normalizedSites = [];

    for (const site of parsed.sites) {
      const runtime = detectSiteRuntime(site);
      let compatible = runtime !== 'unknown';
      let warning = '';

      if (runtime === 'jar') {
        if (!site.jar) {
          compatible = false;
          warning = '缺少 spider JAR 地址';
        } else if (this.jvmBridge.available()) {
          if (!jarDiagnostics.has(site.jar)) {
            try {
              const diag = await this.inspectJar(site.jar);
              jarDiagnostics.set(site.jar, diag);
            } catch (err) {
              jarDiagnostics.set(site.jar, { compatible: false, warning: err.message });
            }
          }
          const diag = jarDiagnostics.get(site.jar);
          if (!diag.compatible) {
            compatible = false;
            warning = diag.warning || '该 JAR 含安卓原生库或不兼容字节码';
          }
        } else {
          compatible = false;
          warning = 'JVM Worker 尚未构建（请先运行 npm run build:jvm）';
        }
      }

      if (warning) warnings.push(`[${site.name}] ${warning}`);
      normalizedSites.push({
        ...site,
        runtime,
        compatible,
        warning,
        subscriptionName: name || baseUrl || '手动导入',
      });
    }

    const readySites = normalizedSites.filter((s) => s.compatible);
    this.store.upsertSites(normalizedSites, {
      parses: parsed.parses,
      lives: parsed.lives,
      flags: parsed.flags,
      rules: parsed.rules,
    });

    return {
      kind: 'single',
      method: parsed.method,
      totalSites: normalizedSites.length,
      readyCount: readySites.length,
      incompatibleCount: normalizedSites.length - readySites.length,
      sites: normalizedSites,
      warnings,
    };
  }

  async _resolveExtString(site) {
    if (site.ext === null || site.ext === undefined) return '';
    if (typeof site.ext === 'string') return site.ext;
    return JSON.stringify(site.ext);
  }

  async callSite(siteKey, method, args = {}) {
    const site = this.store.getSite(siteKey);
    if (!site) {
      const err = new Error(`Site not found: ${siteKey}`);
      err.statusCode = 404;
      throw err;
    }

    const runtime = site.runtime || detectSiteRuntime(site);
    const ext = await this._resolveExtString(site);

    if (runtime === 'js') {
      let scriptCode;
      if (site.inlineScript) {
        scriptCode = site.inlineScript;
      } else {
        // For drpy2 style `api: "drpy2.min.js", ext: "https://.../rule.js"`, prefer ext rule file if api is generic engine name
        let targetScript = site.api;
        if (/drpy/i.test(path.basename(site.api)) && typeof site.ext === 'string' && /\.js(\?|$)/i.test(site.ext)) {
          targetScript = site.ext;
        }
        const scriptFile = await this._resolveLocalOrRemoteFile(targetScript, 'scripts', '.js');
        scriptCode = fs.readFileSync(scriptFile, 'utf8');
      }
      return await this.jsRunner.call(site.key, scriptCode, ext, method, args, {
        allowPrivate: this.allowPrivateNet,
      });
    }

    if (runtime === 'python') {
      const scriptFile = await this._resolveLocalOrRemoteFile(site.api, 'scripts', '.py');
      return await this.pyBridge.callSpider({
        siteKey: site.key,
        scriptPath: scriptFile,
        ext,
        method,
        args,
      });
    }

    if (runtime === 'jar') {
      if (!site.jar) throw new Error(`Site ${siteKey} has no jar configured`);
      const jarFile = await this._resolveLocalOrRemoteFile(site.jar, 'jars', '.jar');
      return await this.jvmBridge.callSpider({
        siteKey: site.key,
        api: site.api,
        ext,
        jarPath: jarFile,
        method,
        args,
      });
    }

    if (runtime === 't4_passthrough') {
      return await this._callT4Passthrough(site, method, args);
    }

    throw new Error(`Unsupported site runtime "${runtime}" for ${siteKey}`);
  }

  async _callT4Passthrough(site, method, args) {
    const u = new URL(site.api);
    if (method === 'home') {
      u.searchParams.set('filter', 'true');
    } else if (method === 'category') {
      u.searchParams.set('t', String(args.tid || ''));
      u.searchParams.set('pg', String(args.pg || '1'));
      if (args.extend && Object.keys(args.extend).length) {
        u.searchParams.set('ext', Buffer.from(JSON.stringify(args.extend)).toString('base64url'));
      }
    } else if (method === 'detail') {
      const ids = Array.isArray(args.ids) ? args.ids.join(',') : String(args.ids || '');
      u.searchParams.set('ids', ids);
    } else if (method === 'search') {
      u.searchParams.set('wd', String(args.key || ''));
      u.searchParams.set('pg', String(args.pg || '1'));
    } else if (method === 'player') {
      u.searchParams.set('play', String(args.id || ''));
      if (args.flag) u.searchParams.set('flag', String(args.flag));
    }
    const resp = await safeFetch(u.toString(), {
      headers: site.header || {},
      allowPrivate: this.allowPrivateNet,
    });
    if (!resp.ok) throw new Error(`Upstream T4 error: HTTP ${resp.status}`);
    return JSON.parse(resp.text);
  }

  async testSite(siteKey) {
    const start = Date.now();
    try {
      const home = await this.callSite(siteKey, 'home', { filter: true });
      const classes = Array.isArray(home?.class) ? home.class.length : 0;
      const items = Array.isArray(home?.list) ? home.list.length : 0;
      return {
        ok: true,
        siteKey,
        latencyMs: Date.now() - start,
        categoryCount: classes,
        sampleCount: items,
      };
    } catch (err) {
      return {
        ok: false,
        siteKey,
        latencyMs: Date.now() - start,
        error: err.message,
      };
    }
  }

  exportTVBoxT4Config(baseOrigin) {
    const cleanBase = baseOrigin.replace(/\/+$/, '');
    const sites = this.store.getSites()
      .filter((s) => s.compatible !== false)
      .map((s) => ({
        key: s.key,
        name: s.name,
        type: 4,
        api: `${cleanBase}/spider/${encodeURIComponent(s.key)}`,
        searchable: s.searchable ? 1 : 0,
        quickSearch: s.searchable ? 1 : 0,
        filterable: s.filterable ? 1 : 0,
      }));
    return {
      spider: '',
      sites,
      parses: this.store.state.parses || [],
      flags: this.store.state.flags || [],
      rules: this.store.state.rules || [],
      lives: this.store.state.lives || [],
    };
  }
}

function md5File(filePath) {
  return crypto.createHash('md5').update(fs.readFileSync(filePath)).digest('hex').toLowerCase();
}
