import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { generateToken } from './security.mjs';

export function detectLanIPv4Addresses() {
  const ifaces = os.networkInterfaces();
  const out = [];
  for (const [name, list] of Object.entries(ifaces)) {
    for (const info of list || []) {
      if (info.family === 'IPv4' && !info.internal) {
        out.push({ interface: name, address: info.address });
      }
    }
  }
  return out;
}

export class CompanionStore {
  constructor(dataDir) {
    this.dataDir = path.resolve(dataDir);
    this.configPath = path.join(this.dataDir, 'companion.json');
    fs.mkdirSync(this.dataDir, { recursive: true });
    this.state = this._load();
  }

  _load() {
    const defaults = {
      schemaVersion: 1,
      port: Number(process.env.VISION_COMPANION_PORT) || 17900,
      lanShareEnabled: process.env.VISION_COMPANION_LAN_SHARE === '1',
      bridgeToken: process.env.VISION_COMPANION_TOKEN || generateToken(24),
      sites: [],
      parses: [],
      lives: [],
      flags: [],
      rules: [],
      subscriptions: [],
    };
    if (!fs.existsSync(this.configPath)) {
      this._persist(defaults);
      return defaults;
    }
    try {
      const parsed = JSON.parse(fs.readFileSync(this.configPath, 'utf8'));
      const envLan = process.env.VISION_COMPANION_LAN_SHARE;
      const merged = {
        ...defaults,
        ...parsed,
        port: Number(process.env.VISION_COMPANION_PORT) || Number(parsed.port) || 17900,
        lanShareEnabled: envLan !== undefined ? envLan === '1' : Boolean(parsed.lanShareEnabled),
        bridgeToken: process.env.VISION_COMPANION_TOKEN || parsed.bridgeToken || generateToken(24),
        sites: Array.isArray(parsed.sites) ? parsed.sites : [],
        parses: Array.isArray(parsed.parses) ? parsed.parses : [],
        lives: Array.isArray(parsed.lives) ? parsed.lives : [],
        flags: Array.isArray(parsed.flags) ? parsed.flags : [],
        rules: Array.isArray(parsed.rules) ? parsed.rules : [],
        subscriptions: Array.isArray(parsed.subscriptions) ? parsed.subscriptions : [],
      };
      return merged;
    } catch {
      this._persist(defaults);
      return defaults;
    }
  }

  _persist(obj = this.state) {
    const tmp = `${this.configPath}.tmp.${process.pid}`;
    fs.writeFileSync(tmp, JSON.stringify(obj, null, 2) + '\n', { mode: 0o600 });
    fs.renameSync(tmp, this.configPath);
  }

  save() {
    this._persist(this.state);
  }

  getToken() {
    return this.state.bridgeToken;
  }

  rotateToken() {
    this.state.bridgeToken = generateToken(24);
    this.save();
    return this.state.bridgeToken;
  }

  setLanShare(enabled) {
    this.state.lanShareEnabled = Boolean(enabled);
    this.save();
    return this.state.lanShareEnabled;
  }

  getSites() {
    return this.state.sites;
  }

  getSite(siteKey) {
    return this.state.sites.find((s) => s.key === siteKey) || null;
  }

  upsertSites(newSites, meta = {}) {
    const byKey = new Map(this.state.sites.map((s) => [s.key, s]));
    for (const s of newSites) {
      byKey.set(s.key, {
        ...byKey.get(s.key),
        ...s,
        updatedAt: Date.now(),
      });
    }
    this.state.sites = Array.from(byKey.values());
    if (Array.isArray(meta.parses) && meta.parses.length) this.state.parses = meta.parses;
    if (Array.isArray(meta.lives) && meta.lives.length) this.state.lives = meta.lives;
    if (Array.isArray(meta.flags) && meta.flags.length) this.state.flags = meta.flags;
    if (Array.isArray(meta.rules) && meta.rules.length) this.state.rules = meta.rules;
    this.save();
    return this.state.sites;
  }

  removeSite(siteKey) {
    const before = this.state.sites.length;
    this.state.sites = this.state.sites.filter((s) => s.key !== siteKey);
    if (this.state.sites.length !== before) {
      this.save();
      return true;
    }
    return false;
  }

  clearSites() {
    this.state.sites = [];
    this.save();
  }
}
