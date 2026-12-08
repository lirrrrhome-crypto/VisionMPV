import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import QRCode from 'qrcode';
import { detectLanIPv4Addresses } from './config.mjs';
import { constantTimeEquals, extractRequestToken } from './security.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PUBLIC_DIR = path.resolve(__dirname, '../public');
const MAX_JSON_BODY = 4 * 1024 * 1024;

function isLoopbackRemote(remoteAddress) {
  if (!remoteAddress) return false;
  return remoteAddress === '127.0.0.1'
    || remoteAddress === '::1'
    || remoteAddress === '::ffff:127.0.0.1';
}

function sendJson(res, status, obj) {
  const payload = JSON.stringify(obj);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
  });
  res.end(payload);
}

async function readJsonBody(req) {
  const chunks = [];
  let total = 0;
  for await (const chunk of req) {
    total += chunk.byteLength;
    if (total > MAX_JSON_BODY) {
      const err = new Error('Request payload too large');
      err.statusCode = 413;
      throw err;
    }
    chunks.push(chunk);
  }
  if (!total) return {};
  return JSON.parse(Buffer.concat(chunks, total).toString('utf8'));
}

function parseExtendQuery(raw) {
  if (!raw) return {};
  try {
    const decoded = Buffer.from(raw, 'base64url').toString('utf8');
    if (decoded.trim().startsWith('{')) return JSON.parse(decoded);
  } catch {}
  try {
    if (raw.trim().startsWith('{')) return JSON.parse(raw);
  } catch {}
  return {};
}

export function createCompanionServer({ store, manager, version = '1.0.0' }) {
  const server = http.createServer(async (req, res) => {
    const reqUrl = new URL(req.url || '/', `http://${req.headers.host || '127.0.0.1'}`);
    const pathname = reqUrl.pathname;
    const isLocalClient = isLoopbackRemote(req.socket?.remoteAddress);

    // Enforce LAN share policy: reject non-loopback requests unless LAN share is explicitly enabled
    if (!isLocalClient && !store.state.lanShareEnabled) {
      return sendJson(res, 403, { ok: false, error: 'LAN sharing is disabled. Enable it in the local control panel.' });
    }

    // Serve the local control panel UI (loopback only, or authenticated)
    if ((pathname === '/' || pathname === '/ui') && req.method === 'GET') {
      if (!isLocalClient) {
        return sendJson(res, 403, { ok: false, error: 'Control panel is restricted to localhost' });
      }
      const html = fs.readFileSync(path.join(PUBLIC_DIR, 'index.html'), 'utf8')
        .replace('__VISION_BOOTSTRAP_TOKEN__', JSON.stringify(store.getToken()));
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store' });
      res.end(html);
      return;
    }

    // Authenticate every API & T4 Bridge endpoint with X-Vision-Bridge-Token / Bearer / ?token=
    const providedToken = extractRequestToken(req, reqUrl);
    if (!constantTimeEquals(providedToken, store.getToken())) {
      return sendJson(res, 401, { ok: false, error: 'Unauthorized: missing or invalid bridge token' });
    }

    try {
      // ---- Vision T4 Bridge v1 Standard Endpoints ----
      if (pathname === '/health' && req.method === 'GET') {
        const sites = store.getSites();
        return sendJson(res, 200, {
          ok: true,
          protocol: 'vision-t4-bridge/1',
          version,
          runtime: 'pc_3in1',
          capabilities: ['js', 'python', ...(manager.jvmBridge.available() ? ['jar'] : [])],
          lanShareEnabled: store.state.lanShareEnabled,
          sitesCount: sites.filter((s) => s.compatible !== false).length,
          runtimes: manager.runtimeStatus(),
        });
      }

      if (pathname === '/config' && req.method === 'GET') {
        const origin = `http://${req.headers.host || `127.0.0.1:${store.state.port}`}`;
        return sendJson(res, 200, manager.exportTVBoxT4Config(origin));
      }

      if (pathname.startsWith('/spider/') && req.method === 'GET') {
        const siteKey = decodeURIComponent(pathname.slice('/spider/'.length));
        const q = reqUrl.searchParams;

        // Dispatch standard TVBox T4 query parameters
        let result;
        if (q.get('do') === 'proxy') {
          const params = Object.fromEntries(q.entries());
          delete params.token;
          const proxyRes = await manager.callSite(siteKey, 'proxy', { params });
          if (!proxyRes) {
            res.writeHead(404);
            res.end('Not found');
            return;
          }
          res.writeHead(proxyRes.status || 200, { 'Content-Type': proxyRes.contentType || 'application/octet-stream' });
          if (proxyRes.bodyBase64) res.end(Buffer.from(proxyRes.bodyBase64, 'base64'));
          else res.end(proxyRes.bodyText || '');
          return;
        }

        if (q.has('play')) {
          result = await manager.callSite(siteKey, 'player', {
            id: q.get('play') || '',
            flag: q.get('flag') || '',
            vipFlags: [],
          });
        } else if (q.has('ids')) {
          const ids = (q.get('ids') || '').split(',').map((s) => s.trim()).filter(Boolean);
          result = await manager.callSite(siteKey, 'detail', { ids });
        } else if (q.has('wd')) {
          result = await manager.callSite(siteKey, 'search', {
            key: q.get('wd') || '',
            quick: q.get('quick') === 'true' || q.get('quick') === '1',
            pg: q.get('pg') || '1',
          });
        } else if (q.has('t')) {
          const extend = parseExtendQuery(q.get('ext') || q.get('f') || '');
          result = await manager.callSite(siteKey, 'category', {
            tid: q.get('t') || '',
            pg: q.get('pg') || '1',
            filter: Object.keys(extend).length > 0,
            extend,
          });
        } else {
          result = await manager.callSite(siteKey, 'home', {
            filter: q.get('filter') !== 'false',
          });
        }
        return sendJson(res, 200, result ?? {});
      }

      if (pathname.startsWith('/proxy/') && req.method === 'GET') {
        const siteKey = decodeURIComponent(pathname.slice('/proxy/'.length));
        const params = Object.fromEntries(reqUrl.searchParams.entries());
        delete params.token;
        const proxyRes = await manager.callSite(siteKey, 'proxy', { params });
        if (!proxyRes) {
          res.writeHead(404);
          res.end('Not found');
          return;
        }
        res.writeHead(proxyRes.status || 200, { 'Content-Type': proxyRes.contentType || 'application/octet-stream' });
        if (proxyRes.bodyBase64) res.end(Buffer.from(proxyRes.bodyBase64, 'base64'));
        else res.end(proxyRes.bodyText || '');
        return;
      }

      // ---- Management Control Plane API (/api/*, restricted to localhost for mutations) ----
      if (pathname === '/api/status' && req.method === 'GET') {
        const lanAddrs = detectLanIPv4Addresses();
        const port = server.address()?.port || store.state.port;
        const primaryLan = lanAddrs[0]?.address || '127.0.0.1';
        return sendJson(res, 200, {
          ok: true,
          data: {
            version,
            port,
            lanShareEnabled: store.state.lanShareEnabled,
            token: isLocalClient ? store.getToken() : undefined,
            localOrigin: `http://127.0.0.1:${port}`,
            lanOrigin: `http://${primaryLan}:${port}`,
            lanAddresses: lanAddrs,
            runtimes: manager.runtimeStatus(),
            sites: store.getSites(),
          },
        });
      }

      if (!isLocalClient) {
        return sendJson(res, 403, { ok: false, error: 'Management mutations are restricted to localhost' });
      }

      if (pathname === '/api/subscriptions/import' && req.method === 'POST') {
        const body = await readJsonBody(req);
        const result = await manager.importSubscription(body);
        return sendJson(res, 200, { ok: true, data: result });
      }

      if (pathname === '/api/sites' && req.method === 'GET') {
        return sendJson(res, 200, { ok: true, data: store.getSites() });
      }

      if (pathname === '/api/sites' && req.method === 'POST') {
        const body = await readJsonBody(req);
        if (!body.key || !body.api) {
          return sendJson(res, 400, { ok: false, error: 'Missing required fields: key, api' });
        }
        const site = {
          key: String(body.key).trim(),
          name: String(body.name || body.key).trim(),
          type: typeof body.type === 'number' ? body.type : 3,
          api: String(body.api).trim(),
          jar: String(body.jar || '').trim(),
          ext: body.ext ?? '',
          inlineScript: body.inlineScript || undefined,
          searchable: body.searchable !== false,
          filterable: body.filterable !== false,
          compatible: true,
        };
        store.upsertSites([site]);
        return sendJson(res, 200, { ok: true, data: store.getSite(site.key) });
      }

      if (pathname.startsWith('/api/sites/') && pathname.endsWith('/test') && req.method === 'POST') {
        const key = decodeURIComponent(pathname.slice('/api/sites/'.length, -'/test'.length));
        const resTest = await manager.testSite(key);
        return sendJson(res, 200, { ok: true, data: resTest });
      }

      if (pathname.startsWith('/api/sites/') && req.method === 'DELETE') {
        const key = decodeURIComponent(pathname.slice('/api/sites/'.length));
        const removed = store.removeSite(key);
        return sendJson(res, removed ? 200 : 404, { ok: removed, error: removed ? undefined : 'Site not found' });
      }

      if (pathname === '/api/jar/inspect' && req.method === 'POST') {
        const body = await readJsonBody(req);
        const diag = await manager.inspectJar(body.jar || body.path || '');
        return sendJson(res, 200, { ok: true, data: diag });
      }

      if (pathname === '/api/lan-share' && req.method === 'POST') {
        const body = await readJsonBody(req);
        const enabled = store.setLanShare(Boolean(body.enabled));
        const boundAddr = server.address()?.address || '127.0.0.1';
        const restartRequired = enabled && (boundAddr === '127.0.0.1' || boundAddr === '::1');
        return sendJson(res, 200, { ok: true, data: { lanShareEnabled: enabled, restartRequired } });
      }

      if (pathname === '/api/token/rotate' && req.method === 'POST') {
        const token = store.rotateToken();
        return sendJson(res, 200, { ok: true, data: { token } });
      }

      if (pathname === '/api/qr.svg' && req.method === 'GET') {
        const port = server.address()?.port || store.state.port;
        const lanAddrs = detectLanIPv4Addresses();
        const host = store.state.lanShareEnabled && lanAddrs[0]?.address ? lanAddrs[0].address : '127.0.0.1';
        const pairingPayload = JSON.stringify({
          type: 'vision-t4-bridge',
          version: 1,
          origin: `http://${host}:${port}`,
          configUrl: `http://${host}:${port}/config`,
          token: store.getToken(),
        });
        const svg = await QRCode.toString(pairingPayload, { type: 'svg', margin: 1, width: 196 });
        res.writeHead(200, { 'Content-Type': 'image/svg+xml; charset=utf-8', 'Cache-Control': 'no-store' });
        res.end(svg);
        return;
      }

      return sendJson(res, 404, { ok: false, error: `Unknown endpoint: ${pathname}` });
    } catch (err) {
      const code = Number(err.statusCode) || 500;
      return sendJson(res, code, { ok: false, error: err.message || 'Internal error' });
    }
  });

  return server;
}
