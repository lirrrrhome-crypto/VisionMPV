import crypto from 'node:crypto';
import dns from 'node:dns/promises';
import net from 'node:net';
import path from 'node:path';

export function generateToken(bytes = 32) {
  return crypto.randomBytes(bytes).toString('hex');
}

export function constantTimeEquals(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string' || a.length === 0 || b.length === 0) {
    return false;
  }
  const ba = Buffer.from(a, 'utf8');
  const bb = Buffer.from(b, 'utf8');
  if (ba.length !== bb.length) return false;
  return crypto.timingSafeEqual(ba, bb);
}

export function extractRequestToken(req, urlObj) {
  const headerToken = req.headers['x-vision-bridge-token'];
  if (typeof headerToken === 'string' && headerToken.trim()) {
    return headerToken.trim();
  }
  const auth = req.headers['authorization'];
  if (typeof auth === 'string' && auth.toLowerCase().startsWith('bearer ')) {
    return auth.slice(7).trim();
  }
  if (urlObj && urlObj.searchParams.has('token')) {
    return (urlObj.searchParams.get('token') || '').trim();
  }
  return '';
}

export function isBlockedIP(ip) {
  const family = net.isIP(ip);
  if (family === 4) {
    const parts = ip.split('.').map(Number);
    const [a, b] = parts;
    if (a === 0 || a === 10 || a === 127) return true;
    if (a === 100 && b >= 64 && b <= 127) return true; // CGNAT
    if (a === 169 && b === 254) return true;           // Link-local / Cloud metadata
    if (a === 172 && b >= 16 && b <= 31) return true;  // RFC1918
    if (a === 192 && b === 168) return true;           // RFC1918
    if (a === 198 && (b === 18 || b === 19)) return true;
    if (a >= 224) return true;                         // Multicast / reserved
    return false;
  }
  if (family === 6) {
    const lower = ip.toLowerCase();
    if (lower === '::' || lower === '::1') return true;
    if (lower.startsWith('fc') || lower.startsWith('fd')) return true; // ULA fc00::/7
    if (lower.startsWith('fe8') || lower.startsWith('fe9') || lower.startsWith('fea') || lower.startsWith('feb')) return true;
    if (lower.startsWith('ff')) return true;
    if (lower.startsWith('::ffff:')) {
      return isBlockedIP(lower.slice(7));
    }
    return false;
  }
  return true;
}

export function isBlockedHostname(hostname) {
  const h = (hostname || '').trim().toLowerCase().replace(/^\[|\]$/g, '');
  if (!h) return true;
  if (h === 'localhost' || h.endsWith('.localhost') || h.endsWith('.local') || h === 'metadata.google.internal') {
    return true;
  }
  if (net.isIP(h)) {
    return isBlockedIP(h);
  }
  return false;
}

export async function validateOutboundUrl(rawUrl, { allowPrivate = false } = {}) {
  let u;
  try {
    u = new URL(rawUrl);
  } catch {
    throw new Error(`Invalid URL: ${rawUrl}`);
  }
  if (u.protocol !== 'http:' && u.protocol !== 'https:') {
    throw new Error(`Blocked URL protocol: ${u.protocol}`);
  }
  const allow = allowPrivate || process.env.VISION_COMPANION_ALLOW_PRIVATE_NET === '1';
  if (allow) return u;

  if (isBlockedHostname(u.hostname)) {
    throw new Error(`SSRF blocked private/local host: ${u.hostname}`);
  }
  if (!net.isIP(u.hostname)) {
    const records = await dns.lookup(u.hostname, { all: true });
    if (!records.length) {
      throw new Error(`DNS resolution failed for ${u.hostname}`);
    }
    for (const rec of records) {
      if (isBlockedIP(rec.address)) {
        throw new Error(`SSRF blocked private/internal IP ${rec.address} for host ${u.hostname}`);
      }
    }
  }
  return u;
}

/**
 * SSRF-guarded fetch wrapper that re-validates every redirect hop.
 */
export async function safeFetch(rawUrl, options = {}) {
  const {
    method = 'GET',
    headers = {},
    body = undefined,
    timeoutMs = 15000,
    maxBytes = 8 * 1024 * 1024,
    allowPrivate = false,
    maxRedirects = 5,
  } = options;

  let currentUrl = rawUrl;
  let currentMethod = method.toUpperCase();
  let currentBody = body;

  for (let hop = 0; hop <= maxRedirects; hop++) {
    const u = await validateOutboundUrl(currentUrl, { allowPrivate });
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const resp = await fetch(u.toString(), {
        method: currentMethod,
        headers: {
          'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
          ...headers,
        },
        body: currentBody,
        redirect: 'manual',
        signal: controller.signal,
      });

      if (resp.status >= 300 && resp.status < 400) {
        const loc = resp.headers.get('location');
        if (loc && hop < maxRedirects) {
          currentUrl = new URL(loc, u).toString();
          if (resp.status === 301 || resp.status === 302 || resp.status === 303) {
            currentMethod = 'GET';
            currentBody = undefined;
          }
          continue;
        }
      }

      const chunks = [];
      let total = 0;
      if (resp.body) {
        for await (const chunk of resp.body) {
          total += chunk.byteLength;
          if (total > maxBytes) {
            throw new Error(`Response body exceeded limit (${maxBytes} bytes)`);
          }
          chunks.push(chunk);
        }
      }
      const buffer = Buffer.concat(chunks, total);
      const respHeaders = {};
      resp.headers.forEach((v, k) => { respHeaders[k.toLowerCase()] = v; });
      return {
        status: resp.status,
        ok: resp.ok,
        url: u.toString(),
        headers: respHeaders,
        buffer,
        text: buffer.toString('utf8'),
      };
    } finally {
      clearTimeout(timer);
    }
  }
  throw new Error('Too many redirects');
}

export function resolveSafeChildPath(baseDir, childName) {
  const root = path.resolve(baseDir);
  const resolved = path.resolve(root, childName);
  if (resolved !== root && !resolved.startsWith(root + path.sep)) {
    throw new Error(`Path traversal blocked: ${childName}`);
  }
  return resolved;
}
