import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

import { startCompanion } from '../gateway/src/index.mjs';
import { CompanionStore } from '../gateway/src/config.mjs';
import { decodeTVBoxPayload, parseTVBoxConfig } from '../gateway/src/tvbox-decoder.mjs';
import { validateOutboundUrl } from '../gateway/src/security.mjs';
import { JsSpiderRunner } from '../gateway/src/workers/js-runner.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '..');
const FIXTURES = path.join(__dirname, 'fixtures');
const SDK_JAR = path.join(ROOT, 'jvm-worker/build/libs/vision-catvod-sdk.jar');

function findAndroidD8() {
  const roots = [
    process.env.ANDROID_HOME,
    process.env.ANDROID_SDK_ROOT,
    path.join(os.homedir(), 'Library/Android/sdk'),
    path.join(os.homedir(), 'Android/Sdk'),
  ].filter(Boolean);

  for (const sdkRoot of roots) {
    const btDir = path.join(sdkRoot, 'build-tools');
    if (!fs.existsSync(btDir)) continue;
    const versions = fs.readdirSync(btDir).sort().reverse();
    for (const v of versions) {
      const candidate = path.join(btDir, v, process.platform === 'win32' ? 'd8.bat' : 'd8');
      if (fs.existsSync(candidate)) return candidate;
    }
  }
  return null;
}

function buildSampleSpiderJars(tmpDir) {
  const classesDir = path.join(tmpDir, 'classes');
  fs.mkdirSync(classesDir, { recursive: true });
  const srcCopy = path.join(tmpDir, 'SampleDex.java');
  fs.copyFileSync(path.join(FIXTURES, 'SampleDexSpider.java'), srcCopy);

  execFileSync('javac', [
    '--release', '17',
    '-cp', SDK_JAR,
    '-d', classesDir,
    srcCopy,
  ], { stdio: 'pipe' });

  // 1) Pure JVM jar
  const jvmJar = path.join(tmpDir, 'sample-jvm.jar');
  execFileSync('jar', ['cf', jvmJar, '-C', classesDir, '.'], { stdio: 'pipe' });

  // 2) Real Android Dalvik classes.dex-only jar (via Android SDK d8 when available)
  let dexJar = null;
  let armoredJar = null;
  const d8 = findAndroidD8();
  if (d8) {
    const dexOutDir = path.join(tmpDir, 'dex_out');
    fs.mkdirSync(dexOutDir, { recursive: true });
    const classFile = path.join(classesDir, 'com/github/catvod/spider/SampleDex.class');
    execFileSync(d8, ['--min-api', '24', '--output', dexOutDir, classFile], { stdio: 'pipe' });

    dexJar = path.join(tmpDir, 'sample-dex.jar');
    execFileSync('jar', ['cf', dexJar, '-C', dexOutDir, 'classes.dex'], { stdio: 'pipe' });

    // 3) Armored native .so jar fixture (classes.dex + lib/arm64-v8a/libguard.so)
    const armoredDir = path.join(tmpDir, 'armored_src');
    fs.mkdirSync(path.join(armoredDir, 'lib/arm64-v8a'), { recursive: true });
    fs.copyFileSync(path.join(dexOutDir, 'classes.dex'), path.join(armoredDir, 'classes.dex'));
    fs.writeFileSync(path.join(armoredDir, 'lib/arm64-v8a/libguard.so'), Buffer.from('\x7fELFmock'));
    armoredJar = path.join(tmpDir, 'sample-armored.jar');
    execFileSync('jar', ['cf', armoredJar, '-C', armoredDir, '.'], { stdio: 'pipe' });
  }

  return { jvmJar, dexJar, armoredJar };
}

test('TVBox decoder handles JSON5 comments, **base64, AES-CBC 2423, AES-ECB, and storeHouse', () => {
  // 1. JSON5 comments & trailing comma
  const json5 = `{
    // line comment
    /* block comment */
    "spider": "./fan.jar",
    "sites": [{ "key": "s1", "name": "Test", "type": 3, "api": "./a.py", },],
  }`;
  const p1 = parseTVBoxConfig(Buffer.from(json5), 'https://repo.example.org/cfg/box.json');
  assert.equal(p1.kind, 'single');
  assert.equal(p1.spider, 'https://repo.example.org/cfg/fan.jar');
  assert.equal(p1.sites[0].api, 'https://repo.example.org/cfg/a.py');

  // 2. Disguised image **base64
  const plainJson = JSON.stringify({ sites: [{ key: 'b1', name: 'B64', type: 1, api: 'https://a.example.org/api' }] });
  const starBuf = Buffer.concat([Buffer.from('PNG89FAKEHEADER**'), Buffer.from(Buffer.from(plainJson).toString('base64'))]);
  const dStar = decodeTVBoxPayload(starBuf);
  assert.equal(dStar.method, 'base64_star');
  assert.equal(JSON.parse(dStar.text).sites[0].key, 'b1');

  // 3. AES-CBC 2423...2324
  const keyStr = 'mysecretkey';
  const ivStr = '1700000000000'; // 13 chars -> 26 hex chars
  const pad16 = (s) => { const b = Buffer.alloc(16, '0'); Buffer.from(s).copy(b); return b; };
  const cipher = crypto.createCipheriv('aes-128-cbc', pad16(keyStr), pad16(ivStr));
  const enc = Buffer.concat([cipher.update(Buffer.from(plainJson)), cipher.final()]).toString('hex');
  const payload2423 = '2423' + Buffer.from(keyStr).toString('hex') + '2324' + enc + Buffer.from(ivStr).toString('hex');
  const dCbc = decodeTVBoxPayload(Buffer.from(payload2423));
  assert.equal(dCbc.method, 'aes_cbc_2423');
  assert.equal(JSON.parse(dCbc.text).sites[0].key, 'b1');

  // 4. AES-ECB url;key
  const ecbCipher = crypto.createCipheriv('aes-128-ecb', pad16('ecbpass'), null);
  const ecbHex = Buffer.concat([ecbCipher.update(Buffer.from(plainJson)), ecbCipher.final()]).toString('hex');
  const dEcb = decodeTVBoxPayload(Buffer.from(ecbHex), 'ecbpass');
  assert.equal(dEcb.method, 'aes_ecb');
  assert.equal(JSON.parse(dEcb.text).sites[0].key, 'b1');

  // 5. storeHouse multi-repo
  const multi = parseTVBoxConfig(Buffer.from(JSON.stringify({
    storeHouse: [{ sourceName: '主仓', sourceUrl: './sub/main.json' }],
  })), 'https://repo.example.org/root.json');
  assert.equal(multi.kind, 'storehouse');
  assert.equal(multi.repos[0].url, 'https://repo.example.org/sub/main.json');
});

test('SSRF guard blocks loopback, private LAN, and cloud metadata endpoints', async () => {
  const prev = process.env.VISION_COMPANION_ALLOW_PRIVATE_NET;
  delete process.env.VISION_COMPANION_ALLOW_PRIVATE_NET;
  try {
    await assert.rejects(() => validateOutboundUrl('http://127.0.0.1:17889/api/v1/status'), /SSRF blocked/);
    await assert.rejects(() => validateOutboundUrl('http://localhost:17900/health'), /SSRF blocked/);
    await assert.rejects(() => validateOutboundUrl('http://169.254.169.254/latest/meta-data/'), /SSRF blocked/);
    await assert.rejects(() => validateOutboundUrl('http://192.168.1.1/admin'), /SSRF blocked/);
    await assert.rejects(() => validateOutboundUrl('file:///etc/passwd'), /Blocked URL protocol/);
  } finally {
    if (prev !== undefined) process.env.VISION_COMPANION_ALLOW_PRIVATE_NET = prev;
  }
});

test('End-to-end 3-in-1 Companion: Auth + JS (drpy & CatVod) + Python + Real Dalvik DEX JAR + Armored .so Preflight', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'vision-companion-e2e-'));
  const { jvmJar, dexJar, armoredJar } = buildSampleSpiderJars(tmpDir);

  const companion = await startCompanion({
    port: 0,
    host: '127.0.0.1',
    dataDir: path.join(tmpDir, 'data'),
    cacheDir: path.join(tmpDir, 'cache'),
    lanShareEnabled: false,
  });

  const base = `http://127.0.0.1:${companion.port}`;
  const authHeaders = { 'X-Vision-Bridge-Token': companion.token };

  try {
    // 1. Auth enforcement: missing/wrong token -> 401
    const unauth = await fetch(`${base}/health`);
    assert.equal(unauth.status, 401);

    const wrongTok = await fetch(`${base}/health`, { headers: { 'X-Vision-Bridge-Token': 'wrong-token' } });
    assert.equal(wrongTok.status, 401);

    // 2. Valid health check (Bearer token also accepted)
    const healthResp = await fetch(`${base}/health`, { headers: { Authorization: `Bearer ${companion.token}` } });
    assert.equal(healthResp.status, 200);
    const health = await healthResp.json();
    assert.equal(health.ok, true);
    assert.equal(health.protocol, 'vision-t4-bridge/1');
    assert.equal(health.lanShareEnabled, false);
    assert.ok(health.capabilities.includes('js'));
    assert.ok(health.capabilities.includes('python'));
    assert.ok(health.capabilities.includes('jar'));

    // 3. Import a single TVBox subscription mixing drpy JS, CatVod JS, Python, real DEX JAR, JVM JAR, and Armored .so JAR
    const jarForTest = dexJar || jvmJar;
    const tvboxJson = {
      spider: jarForTest,
      sites: [
        { key: 'drpy_demo', name: 'DRPY动态源', type: 3, api: path.join(FIXTURES, 'sample_drpy.js') },
        { key: 'catvod_demo', name: 'CatVod JS源', type: 3, api: path.join(FIXTURES, 'sample_catvod.mjs'), ext: 'hello-cat' },
        { key: 'py_demo', name: 'Python爬虫源', type: 3, api: path.join(FIXTURES, 'SamplePySpider.py'), ext: 'hello-py' },
        { key: 'dex_demo', name: 'DEX纯Java源', type: 3, api: 'csp_SampleDex', ext: 'hello-dex', jar: jarForTest },
        ...(armoredJar ? [{ key: 'armored_demo', name: '加固壳源', type: 3, api: 'csp_SampleDex', jar: armoredJar }] : []),
      ],
    };

    const impResp = await fetch(`${base}/api/subscriptions/import`, {
      method: 'POST',
      headers: { ...authHeaders, 'Content-Type': 'application/json' },
      body: JSON.stringify({ content: JSON.stringify(tvboxJson), name: 'E2E混合仓' }),
    });
    assert.equal(impResp.status, 200);
    const imp = (await impResp.json()).data;
    assert.equal(imp.readyCount, 4);
    if (armoredJar) {
      assert.equal(imp.incompatibleCount, 1);
      const armoredSite = imp.sites.find((s) => s.key === 'armored_demo');
      assert.equal(armoredSite.compatible, false);
      assert.match(armoredSite.warning, /libguard\.so/);
    }

    // 4. Verify exported /config maps all 4 compatible sites into standard TVBox type=4 T4 entries
    const cfgResp = await fetch(`${base}/config`, { headers: authHeaders });
    assert.equal(cfgResp.status, 200);
    const cfg = await cfgResp.json();
    assert.equal(cfg.sites.length, 4);
    for (const s of cfg.sites) {
      assert.equal(s.type, 4);
      assert.ok(s.api.startsWith(`${base}/spider/`));
    }

    // 5. Verify Runtime #1A: DRPY dynamic JS hooks (预处理 + 推荐 + 一级 + 二级 + 搜索 + lazy)
    const drpyHome = await (await fetch(`${base}/spider/drpy_demo?filter=true`, { headers: authHeaders })).json();
    assert.equal(drpyHome.class.length, 2);
    assert.match(drpyHome.list[0].vod_name, /^星际穿越\([0-9a-f]{6}\)$/);
    const drpyCat = await (await fetch(`${base}/spider/drpy_demo?t=movie&pg=2`, { headers: authHeaders })).json();
    assert.equal(drpyCat.list[0].vod_name, '流浪地球 [movie#p2]');
    assert.equal(drpyCat.list[0].vod_pic, 'https://example.org/img/201.jpg');
    const drpyPlay = await (await fetch(`${base}/spider/drpy_demo?play=ep1&flag=main`, { headers: authHeaders })).json();
    assert.equal(drpyPlay.url, 'https://cdn.example.org/stream/ep1.m3u8');

    // 6. Verify Runtime #1B: CatVod ES Module JS spider
    const catHome = await (await fetch(`${base}/spider/catvod_demo`, { headers: authHeaders })).json();
    assert.equal(catHome.list[0].vod_name, 'CatVod演示(hello-cat)');
    const extParam = Buffer.from(JSON.stringify({ year: '2026' })).toString('base64url');
    const catList = await (await fetch(`${base}/spider/catvod_demo?t=1&pg=3&ext=${extParam}`, { headers: authHeaders })).json();
    assert.equal(catList.list[0].vod_name, '分类1-第3页-2026');
    const catPlay = await (await fetch(`${base}/spider/catvod_demo?play=v9&flag=lineA`, { headers: authHeaders })).json();
    assert.equal(catPlay.url, 'https://media.example.org/lineA/v9.m3u8');

    // 7. Verify Runtime #2: Python Worker (home + homeVideo merge, category, detail, search, player, proxy)
    const pyHome = await (await fetch(`${base}/spider/py_demo?filter=true`, { headers: authHeaders })).json();
    assert.equal(pyHome.class.length, 2);
    assert.equal(pyHome.list[0].vod_name, 'Python测试片(ok:hello-py)');
    const pyDetail = await (await fetch(`${base}/spider/py_demo?ids=py_001`, { headers: authHeaders })).json();
    assert.equal(pyDetail.list[0].vod_play_from, 'Py专线');
    const pySearch = await (await fetch(`${base}/spider/py_demo?wd=三体&pg=2`, { headers: authHeaders })).json();
    assert.equal(pySearch.list[0].vod_name, 'Py搜索:三体');
    const pyPlay = await (await fetch(`${base}/spider/py_demo?play=py_play_1&flag=Py`, { headers: authHeaders })).json();
    assert.equal(pyPlay.url, 'https://cdn.example.org/py/Py/py_play_1.m3u8');
    const pyProxy = await (await fetch(`${base}/proxy/py_demo?echo=hello&token=${companion.token}`)).text();
    assert.equal(pyProxy, 'py-proxy:hello');

    // 8. Verify Runtime #3: Real Android Dalvik classes.dex -> dex2jar -> Clean-room Stubs -> JVM Worker!
    if (dexJar) {
      const inspect = (await (await fetch(`${base}/api/jar/inspect`, {
        method: 'POST',
        headers: { ...authHeaders, 'Content-Type': 'application/json' },
        body: JSON.stringify({ jar: dexJar }),
      })).json()).data;
      assert.equal(inspect.format, 'dex');
      assert.equal(inspect.compatible, true);
      assert.ok(inspect.discoveredSpiders.includes('csp_SampleDex'));
    }

    const dexHomeResp = await fetch(`${base}/spider/dex_demo?filter=true`, { headers: authHeaders });
    const dexHome = await dexHomeResp.json();
    assert.equal(dexHomeResp.status, 200, `dexHome failed: ${JSON.stringify(dexHome)}`);
    assert.equal(dexHome.class.length, 2);
    const expectedB64 = Buffer.from('hello-dex').toString('base64');
    assert.equal(dexHome.list[0].vod_name, `DEX测试片:${expectedB64}`);
    const dexCat = await (await fetch(`${base}/spider/dex_demo?t=dex_1&pg=4`, { headers: authHeaders })).json();
    assert.equal(dexCat.list[0].vod_name, 'DEX分类:dex_1#p4');
    const dexDetail = await (await fetch(`${base}/spider/dex_demo?ids=dex_100`, { headers: authHeaders })).json();
    assert.equal(dexDetail.list[0].vod_play_from, 'DEX主线');
    const dexPlay = await (await fetch(`${base}/spider/dex_demo?play=ep7&flag=DEX`, { headers: authHeaders })).json();
    assert.equal(dexPlay.url, 'https://cdn.example.org/dex/DEX/ep7.m3u8');
    const dexProxy = await (await fetch(`${base}/proxy/dex_demo?echo=world&token=${companion.token}`)).text();
    assert.equal(dexProxy, 'dex-proxy:world');

    // 9. Verify QR SVG & control panel HTML endpoints
    const qrResp = await fetch(`${base}/api/qr.svg`, { headers: authHeaders });
    assert.equal(qrResp.status, 200);
    const qrText = await qrResp.text();
    assert.ok(qrText.includes('<svg'));

    const uiResp = await fetch(`${base}/ui`);
    assert.equal(uiResp.status, 200);
    const uiHtml = await uiResp.text();
    assert.ok(uiHtml.includes('Vision Spider Companion'));

    // 10. Verify runtime SSRF blocking inside an untrusted JS spider
    const ssrfSiteResp = await fetch(`${base}/api/sites`, {
      method: 'POST',
      headers: { ...authHeaders, 'Content-Type': 'application/json' },
      body: JSON.stringify({
        key: 'evil_ssrf',
        name: 'SSRF测试',
        type: 3,
        api: 'evil.js',
        inlineScript: `export default { async home() { await req('http://127.0.0.1:17889/api/v1/status'); return { class: [] }; } };`,
      }),
    });
    assert.equal(ssrfSiteResp.status, 200);
    const ssrfCall = await fetch(`${base}/spider/evil_ssrf`, { headers: authHeaders });
    assert.equal(ssrfCall.status, 500);
    const ssrfBody = await ssrfCall.json();
    assert.match(ssrfBody.error, /SSRF blocked/);

    // 11. Verify LAN share toggle & bridge token rotation immediately invalidates old token
    const lanResp = await (await fetch(`${base}/api/lan-share`, {
      method: 'POST',
      headers: { ...authHeaders, 'Content-Type': 'application/json' },
      body: JSON.stringify({ enabled: true }),
    })).json();
    assert.equal(lanResp.data.lanShareEnabled, true);
    assert.equal(lanResp.data.restartRequired, true);

    const rotResp = await (await fetch(`${base}/api/token/rotate`, {
      method: 'POST',
      headers: authHeaders,
    })).json();
    const newToken = rotResp.data.token;
    assert.ok(newToken && newToken !== companion.token);
    assert.equal((await fetch(`${base}/health`, { headers: authHeaders })).status, 401);
    assert.equal((await fetch(`${base}/health`, { headers: { 'X-Vision-Bridge-Token': newToken } })).status, 200);
  } finally {
    await companion.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('JVM worker intentionally omits com.github.catvod.utils.Shell (no OS shell execution SDK)', () => {
  const workerJar = path.join(ROOT, 'jvm-worker/build/libs/vision-jvm-worker.jar');
  const listing = execFileSync('jar', ['tf', workerJar], { encoding: 'utf8' });
  assert.ok(listing.includes('com/github/catvod/crawler/Spider.class'));
  assert.ok(!listing.includes('com/github/catvod/utils/Shell.class'), 'Shell.class must never be exposed');
});

test('Regression guards: concurrent drpy hooks, LAN env override, and JVM SafeHttp/Path hardening', async () => {
  // 1. Concurrent drpy hooks must not clobber MY_CATE / VODS across parallel invocations
  const runner = new JsSpiderRunner();
  const drpyCode = `
    var rule = {
      title: 'ConcurrentDrpy',
      host: '',
      url: '/c/fyclass/fypage',
      一级: 'js: VODS = [{ vod_id: MY_CATE + ":" + MY_PAGE, vod_name: "item-" + MY_CATE }];'
    };
  `;
  const [rA, rB] = await Promise.all([
    runner.call('conc', drpyCode, '', 'category', { tid: 'alpha', pg: '1' }),
    runner.call('conc', drpyCode, '', 'category', { tid: 'beta', pg: '2' }),
  ]);
  assert.equal(rA.list[0].vod_id, 'alpha:1');
  assert.equal(rB.list[0].vod_id, 'beta:2');

  // 2. VISION_COMPANION_LAN_SHARE env var overrides persisted companion.json
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'vision-companion-cfg-'));
  const prevLan = process.env.VISION_COMPANION_LAN_SHARE;
  try {
    delete process.env.VISION_COMPANION_LAN_SHARE;
    const s1 = new CompanionStore(tmpDir);
    assert.equal(s1.state.lanShareEnabled, false);
    process.env.VISION_COMPANION_LAN_SHARE = '1';
    const s2 = new CompanionStore(tmpDir);
    assert.equal(s2.state.lanShareEnabled, true);
  } finally {
    if (prevLan === undefined) delete process.env.VISION_COMPANION_LAN_SHARE;
    else process.env.VISION_COMPANION_LAN_SHARE = prevLan;
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }

  // 3. JVM SafeHttp blocks IP literals at TCP SocketFactory layer & Path.safeChild blocks sibling prefix escape
  const workerJar = path.join(ROOT, 'jvm-worker/build/libs/vision-jvm-worker.jar');
  const checkScript = `
    import com.visionmpv.companion.SafeHttp;
    import com.github.catvod.utils.Path;
    import okhttp3.Request;
    import java.io.File;
    public class AuditCheck {
      public static void main(String[] args) throws Exception {
        if (!SafeHttp.isBlockedHostLiteral("127.0.0.1")) throw new AssertionError("127.0.0.1 not blocked");
        if (!SafeHttp.isBlockedHostLiteral("169.254.169.254")) throw new AssertionError("metadata IP not blocked");
        boolean threw = false;
        try {
          SafeHttp.client().newCall(new Request.Builder().url("http://127.0.0.1:17889/secret").build()).execute().close();
        } catch (Exception e) {
          threw = String.valueOf(e.getMessage()).contains("SSRF");
        }
        if (!threw) throw new AssertionError("OkHttp IP-literal SSRF was not blocked at socket layer");
        File base = new File(System.getProperty("java.io.tmpdir"), "vision_path_tv");
        base.mkdirs();
        boolean escaped = false;
        try { Path.safeChild(base, "../vision_path_tv2/evil.txt"); escaped = true; } catch (SecurityException expected) {}
        if (escaped) throw new AssertionError("Sibling prefix path escape not blocked");
        System.out.println("JVM_AUDIT_OK");
      }
    }
  `;
  const tmpJava = fs.mkdtempSync(path.join(os.tmpdir(), 'vision-jvm-audit-'));
  try {
    const src = path.join(tmpJava, 'AuditCheck.java');
    fs.writeFileSync(src, checkScript, 'utf8');
    execFileSync('javac', ['--release', '17', '-cp', workerJar, '-d', tmpJava, src], { stdio: 'pipe' });
    const out = execFileSync('java', ['-cp', `${workerJar}${path.delimiter}${tmpJava}`, 'AuditCheck'], { encoding: 'utf8' });
    assert.ok(out.includes('JVM_AUDIT_OK'), out);
  } finally {
    fs.rmSync(tmpJava, { recursive: true, force: true });
  }
});
