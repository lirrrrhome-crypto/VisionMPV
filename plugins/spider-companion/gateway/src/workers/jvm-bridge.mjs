import { spawn } from 'node:child_process';
import fs from 'node:fs';
import readline from 'node:readline';

/**
 * Lazy-spawned NDJSON stdio bridge for jvm-worker/build/libs/vision-jvm-worker.jar.
 * Keeps JVM memory at 0 when no .jar spiders are active; isolates DEX/JVM crashes from Gateway.
 */
export class JvmWorkerBridge {
  constructor({ workerJar, dataDir, javaBin, allowPrivateNet = false } = {}) {
    this.workerJar = workerJar;
    this.dataDir = dataDir;
    this.javaBin = javaBin || process.env.VISION_COMPANION_JAVA || 'java';
    this.allowPrivateNet = allowPrivateNet;
    this.proc = null;
    this.readyPromise = null;
    this.nextId = 1;
    this.pending = new Map();
    this.runtimeInfo = null;
  }

  available() {
    return Boolean(this.workerJar && fs.existsSync(this.workerJar));
  }

  status() {
    return {
      available: this.available(),
      running: Boolean(this.proc && !this.proc.killed),
      javaBin: this.javaBin,
      workerJar: this.workerJar,
      info: this.runtimeInfo,
    };
  }

  async ensureStarted() {
    if (!this.available()) {
      throw new Error(`JVM worker jar not built yet (${this.workerJar}). Run: npm run build:jvm`);
    }
    if (this.proc && !this.proc.killed && this.readyPromise) {
      return this.readyPromise;
    }
    this.readyPromise = new Promise((resolve, reject) => {
      const jvmArgs = [
        '-Xmx384m',
        `-Dvision.companion.dataDir=${this.dataDir}`,
        `-Dvision.companion.allowPrivateNet=${this.allowPrivateNet ? 'true' : 'false'}`,
        '-jar',
        this.workerJar,
      ];
      const proc = spawn(this.javaBin, jvmArgs, {
        stdio: ['pipe', 'pipe', 'pipe'],
      });
      this.proc = proc;
      let settled = false;

      const startTimer = setTimeout(() => {
        if (!settled) {
          settled = true;
          this.kill();
          reject(new Error('JVM worker startup timed out'));
        }
      }, 20_000);

      const rl = readline.createInterface({ input: proc.stdout });
      rl.on('line', (line) => {
        const trimmed = line.trim();
        if (!trimmed) return;
        let frame;
        try {
          frame = JSON.parse(trimmed);
        } catch {
          return;
        }
        if (frame.event === 'ready') {
          this.runtimeInfo = frame;
          if (!settled) {
            settled = true;
            clearTimeout(startTimer);
            resolve(frame);
          }
          return;
        }
        const entry = this.pending.get(frame.id);
        if (!entry) return;
        this.pending.delete(frame.id);
        clearTimeout(entry.timer);
        if (frame.ok) entry.resolve(frame.result);
        else entry.reject(new Error(frame.error || 'JVM worker error'));
      });

      proc.stderr.on('data', (chunk) => {
        if (process.env.VISION_COMPANION_DEBUG === '1') {
          process.stderr.write(`[jvm-worker] ${chunk}`);
        }
      });

      proc.on('error', (err) => {
        clearTimeout(startTimer);
        if (!settled) {
          settled = true;
          reject(new Error(`Failed to spawn JVM (${this.javaBin}): ${err.message}`));
        }
        this._rejectAll(err);
        this.proc = null;
        this.readyPromise = null;
      });

      proc.on('exit', (code, signal) => {
        clearTimeout(startTimer);
        const err = new Error(`JVM worker exited (code=${code}, signal=${signal})`);
        if (!settled) {
          settled = true;
          reject(err);
        }
        this._rejectAll(err);
        this.proc = null;
        this.readyPromise = null;
      });
    });
    return this.readyPromise;
  }

  _rejectAll(err) {
    for (const [, entry] of this.pending) {
      clearTimeout(entry.timer);
      entry.reject(err);
    }
    this.pending.clear();
  }

  async _rpc(payload, timeoutMs = 20_000) {
    await this.ensureStarted();
    const id = this.nextId++;
    return await new Promise((resolve, reject) => {
      const timer = setTimeout(() => {
        this.pending.delete(id);
        reject(new Error(`JVM spider call timed out after ${timeoutMs}ms`));
      }, timeoutMs);
      this.pending.set(id, { resolve, reject, timer });
      try {
        this.proc.stdin.write(JSON.stringify({ id, ...payload }) + '\n');
      } catch (err) {
        this.pending.delete(id);
        clearTimeout(timer);
        reject(err);
      }
    });
  }

  async inspectJar(jarPath) {
    return this._rpc({ op: 'inspectJar', jarPath }, 30_000);
  }

  async callSpider({ siteKey, api, ext = '', jarPath, method, args = {}, timeoutMs = 15_000 }) {
    const raw = await this._rpc({ op: 'call', siteKey, api, ext, jarPath, method, args, timeoutMs }, timeoutMs + 5000);
    if (method === 'home' && raw && typeof raw === 'object') {
      const home = parseMaybeJson(raw.home, { class: [] });
      const hv = parseMaybeJson(raw.homeVideo, null);
      if (hv && Array.isArray(hv.list) && hv.list.length && (!home.list || !home.list.length)) {
        home.list = hv.list;
      }
      return home;
    }
    return parseMaybeJson(raw, raw);
  }

  kill() {
    if (this.proc && !this.proc.killed) {
      try { this.proc.kill('SIGKILL'); } catch {}
    }
    this.proc = null;
    this.readyPromise = null;
  }

  async close() {
    if (!this.proc || this.proc.killed) return;
    try {
      await this._rpc({ op: 'shutdown' }, 2000);
    } catch {}
    this.kill();
  }
}

function parseMaybeJson(value, fallback) {
  if (typeof value !== 'string') return value ?? fallback;
  const trimmed = value.trim();
  if (!trimmed) return fallback;
  try {
    return JSON.parse(trimmed);
  } catch {
    return value;
  }
}
