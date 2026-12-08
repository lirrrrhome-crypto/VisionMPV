import crypto from 'node:crypto';
import iconv from 'iconv-lite';

/**
 * Decodes TVBox subscription payloads:
 * - Plain UTF-8 / GBK / JSON5 (comments + trailing commas)
 * - AES-128-CBC ("2423<keyHex>2324<cipherHex><26-hex-iv>") with optional binary prefix
 * - AES-128-ECB ("url;key")
 * - Disguised image/prefix "**<base64>"
 * - Pure Base64 JSON
 */
export function splitUrlAndKey(rawUrl) {
  const s = (rawUrl || '').trim();
  const idx = s.indexOf(';');
  if (idx > 0 && !s.includes(';md5;')) {
    return { url: s.slice(0, idx).trim(), key: s.slice(idx + 1).trim() };
  }
  return { url: s, key: '' };
}

function padKey16(str) {
  const buf = Buffer.alloc(16, '0');
  Buffer.from(str, 'utf8').copy(buf, 0, 0, 16);
  return buf;
}

function tryDecodeAesCbc2423(buf) {
  const ascii = buf.toString('latin1');
  const start = ascii.indexOf('2423');
  if (start < 0) return null;
  const cleaned = ascii.slice(start).replace(/\s+/g, '');
  const sep = cleaned.indexOf('2324');
  if (sep < 6 || cleaned.length < sep + 4 + 26) return null;
  try {
    const keyHex = cleaned.slice(4, sep);
    const keyStr = Buffer.from(keyHex, 'hex').toString('utf8').toLowerCase();
    const ivHex = cleaned.slice(-26);
    const ivStr = Buffer.from(ivHex, 'hex').toString('utf8').toLowerCase();
    const cipherHex = cleaned.slice(sep + 4, -26);
    const decipher = crypto.createDecipheriv('aes-128-cbc', padKey16(keyStr), padKey16(ivStr));
    return Buffer.concat([decipher.update(Buffer.from(cipherHex, 'hex')), decipher.final()]);
  } catch {
    return null;
  }
}

function tryDecodeAesEcb(buf, keyHint) {
  if (!keyHint) return null;
  const key = padKey16(keyHint);
  const text = buf.toString('utf8').trim();
  const candidates = [];
  if (/^[0-9a-fA-F\s]+$/.test(text) && text.replace(/\s+/g, '').length % 32 === 0) {
    candidates.push(Buffer.from(text.replace(/\s+/g, ''), 'hex'));
  }
  try {
    candidates.push(Buffer.from(text, 'base64'));
  } catch {}
  candidates.push(buf);

  for (const raw of candidates) {
    if (!raw.length || raw.length % 16 !== 0) continue;
    try {
      const decipher = crypto.createDecipheriv('aes-128-ecb', key, null);
      const out = Buffer.concat([decipher.update(raw), decipher.final()]);
      const str = out.toString('utf8').trim();
      if (str.startsWith('{') || str.startsWith('[')) return out;
    } catch {}
  }
  return null;
}

function tryDecodeBase64Star(buf) {
  const marker = Buffer.from('**');
  const idx = buf.indexOf(marker);
  if (idx < 0 || idx > 512 * 1024) return null;
  const b64 = buf.subarray(idx + 2).toString('ascii').replace(/\s+/g, '');
  if (b64.length < 16) return null;
  try {
    const decoded = Buffer.from(b64, 'base64');
    const preview = decoded.toString('utf8').trim();
    if (preview.startsWith('{') || preview.startsWith('[') || preview.includes('"sites"') || preview.includes('"urls"')) {
      return decoded;
    }
  } catch {}
  return null;
}

function looksPlainJson(text) {
  const t = text.replace(/^\uFEFF/, '').trim();
  return t.startsWith('{') || t.startsWith('[');
}

export function stripJsonComments(src) {
  const input = src.replace(/^\uFEFF/, '');
  let out = '';
  let inStr = false;
  let escaped = false;
  let atLineStart = true;

  for (let i = 0; i < input.length; i++) {
    const ch = input[i];
    if (inStr) {
      out += ch;
      if (escaped) escaped = false;
      else if (ch === '\\') escaped = true;
      else if (ch === '"') inStr = false;
      continue;
    }
    if (ch === '"') {
      inStr = true;
      atLineStart = false;
      out += ch;
      continue;
    }
    if (ch === '#' && atLineStart) {
      while (i < input.length && input[i] !== '\n') i++;
      if (i < input.length) { out += '\n'; atLineStart = true; }
      continue;
    }
    if (ch === '/' && i + 1 < input.length) {
      if (input[i + 1] === '/') {
        i += 2;
        while (i < input.length && input[i] !== '\n') i++;
        if (i < input.length) { out += '\n'; atLineStart = true; }
        continue;
      }
      if (input[i + 1] === '*') {
        i += 2;
        while (i + 1 < input.length && !(input[i] === '*' && input[i + 1] === '/')) {
          if (input[i] === '\n') { out += '\n'; atLineStart = true; }
          i++;
        }
        i++;
        continue;
      }
    }
    if (ch === '\n') atLineStart = true;
    else if (ch !== ' ' && ch !== '\t' && ch !== '\r') atLineStart = false;
    out += ch;
  }

  // Strip trailing commas before } or ] outside strings
  let finalOut = '';
  inStr = false;
  escaped = false;
  for (let i = 0; i < out.length; i++) {
    const ch = out[i];
    if (inStr) {
      finalOut += ch;
      if (escaped) escaped = false;
      else if (ch === '\\') escaped = true;
      else if (ch === '"') inStr = false;
      continue;
    }
    if (ch === '"') {
      inStr = true;
      finalOut += ch;
      continue;
    }
    if (ch === ',') {
      let j = i + 1;
      while (j < out.length && (out[j] === ' ' || out[j] === '\t' || out[j] === '\r' || out[j] === '\n')) j++;
      if (j < out.length && (out[j] === '}' || out[j] === ']')) continue;
    }
    finalOut += ch;
  }
  return finalOut;
}

export function decodeTVBoxPayload(rawBuffer, ecbKey = '') {
  let buf = Buffer.isBuffer(rawBuffer) ? rawBuffer : Buffer.from(rawBuffer || '', 'utf8');
  let method = 'plain';

  for (let layer = 0; layer < 3; layer++) {
    const utf8 = buf.toString('utf8').replace(/^\uFEFF/, '').trim();
    if (!ecbKey && looksPlainJson(utf8)) {
      return { text: utf8, method };
    }
    const cbc = tryDecodeAesCbc2423(buf);
    if (cbc) {
      buf = cbc;
      method = 'aes_cbc_2423';
      continue;
    }
    if (ecbKey) {
      const ecb = tryDecodeAesEcb(buf, ecbKey);
      if (ecb) {
        buf = ecb;
        ecbKey = '';
        method = 'aes_ecb';
        continue;
      }
    }
    const star = tryDecodeBase64Star(buf);
    if (star) {
      buf = star;
      method = 'base64_star';
      continue;
    }
    if (/^[A-Za-z0-9+/=\s]+$/.test(utf8) && utf8.length >= 24) {
      try {
        const b64 = Buffer.from(utf8.replace(/\s+/g, ''), 'base64');
        if (looksPlainJson(b64.toString('utf8'))) {
          buf = b64;
          method = 'base64';
          continue;
        }
      } catch {}
    }
    break;
  }

  let text = buf.toString('utf8');
  if (text.includes('\uFFFD')) {
    text = iconv.decode(buf, 'gb18030');
    if (method === 'plain') method = 'gb18030';
  }
  return { text: text.replace(/^\uFEFF/, '').trim(), method };
}

export function resolveRelativeRef(baseUrl, ref) {
  if (typeof ref !== 'string') return ref;
  const s = ref.trim();
  if (!s || !baseUrl) return s;
  if (/^(https?:|file:|csp_|push_agent|clan:|assets:)/i.test(s)) return s;
  if (s.startsWith('./') || s.startsWith('../') || s.startsWith('/')) {
    try {
      const md5Idx = s.indexOf(';md5;');
      if (md5Idx > 0) {
        const pathPart = s.slice(0, md5Idx);
        const suffix = s.slice(md5Idx);
        return new URL(pathPart, baseUrl).toString() + suffix;
      }
      return new URL(s, baseUrl).toString();
    } catch {
      return s;
    }
  }
  return s;
}

export function parseTVBoxConfig(rawBuffer, sourceUrl = '', ecbKey = '') {
  const { text, method } = decodeTVBoxPayload(rawBuffer, ecbKey);
  const cleaned = stripJsonComments(text);
  const doc = JSON.parse(cleaned);

  if (Array.isArray(doc.storeHouse) && doc.storeHouse.length > 0) {
    return {
      kind: 'storehouse',
      method,
      repos: doc.storeHouse.map((r) => ({
        name: r.sourceName || r.name || '未命名仓库',
        url: resolveRelativeRef(sourceUrl, r.sourceUrl || r.url || ''),
      })).filter((r) => r.url),
    };
  }

  if (Array.isArray(doc.urls) && doc.urls.length > 0 && !Array.isArray(doc.sites)) {
    return {
      kind: 'multirepo',
      method,
      repos: doc.urls.map((r) => ({
        name: r.name || '未命名子仓',
        url: resolveRelativeRef(sourceUrl, r.url || ''),
      })).filter((r) => r.url),
    };
  }

  const globalJar = resolveRelativeRef(sourceUrl, doc.spider || '');
  const sites = (Array.isArray(doc.sites) ? doc.sites : []).map((site, idx) => {
    const key = String(site.key || `site_${idx + 1}`).trim();
    const api = resolveRelativeRef(sourceUrl, String(site.api || '').trim());
    const jar = resolveRelativeRef(sourceUrl, String(site.jar || '').trim()) || globalJar;
    let ext = site.ext;
    if (typeof ext === 'string') {
      ext = resolveRelativeRef(sourceUrl, ext);
    }
    return {
      key,
      name: String(site.name || key).trim(),
      type: typeof site.type === 'number' ? site.type : 3,
      api,
      ext: ext ?? '',
      jar,
      searchable: site.searchable !== 0,
      filterable: site.filterable !== 0,
      playUrl: String(site.playUrl || ''),
      header: site.header || site.headers || undefined,
    };
  });

  return {
    kind: 'single',
    method,
    spider: globalJar,
    sites,
    parses: Array.isArray(doc.parses) ? doc.parses : [],
    lives: Array.isArray(doc.lives) ? doc.lives : [],
    flags: Array.isArray(doc.flags) ? doc.flags : [],
    rules: Array.isArray(doc.rules) ? doc.rules : [],
  };
}
