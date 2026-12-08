import { spawn } from 'node:child_process';
import path from 'node:path';
import readline from 'node:readline';

/**
 * Lazy-spawned NDJSON stdio bridge for python-worker/worker.py.
 * Zero resident Python memory when no .py sites are invoked; auto-restarts on crash or timeout.
 */
export class PythonWorkerBridge {
  constructor({ workerScript, pythonBin, allowPrivateNet = false } = {}) {
    this.workerScript = workerScript;
    this.pythonBin = pythonBin || process.env.VISION_COMPANION_PYTHON || (process.platform === 'win32' ? 'python' : 'python3');
    this.allowPrivateNet = allowPrivateNet;
    this.proc = null;
    this.readyPromise = null;
    this.nextId = 1;
    this.pending = new Map();
    this.runtimeInfo = null;
  }

  status() {
    return {
      running: Boolean(this.proc && !this.proc.killed),
      pythonBin: this.pythonBin,
      info: this.runtimeInfo,
    };
  }

  async ensureStarted() {
    if (this.proc && !this.proc.killed && this.readyPromise) {
      return this.readyPromise;
    }
    this.readyPromise = new Promise((resolve, reject) => {
      const env = {
        ...process.env,
        PYTHONUNBUFFERED: '1',
        PYTHONDONTWRITEBYTECODE: '1',
        VISION_COMPANION_ALLOW_PRIVATE_NET: this.allowPrivateNet ? '1' : '0',
      };
      const proc = spawn(this.pythonBin, ['-I', this.workerScript], {
        stdio: ['pipe', 'pipe', 'pipe'],
        env,
        cwd: path.dirname(this.workerScript),
      });
      this.proc = proc;
      let settled = false;

      const startTimer = setTimeout(() => {
        if (!settled) {
          settled = true;
          this.kill();
          reject(new Error('Python worker startup timed out'));
        }
      }, 15_000);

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
        else entry.reject(new Error(frame.error || 'Python worker error'));
      });

      proc.stderr.on('data', (chunk) => {
        if (process.env.VISION_COMPANION_DEBUG === '1') {
          process.stderr.write(`[py-worker] ${chunk}`);
        }
      });

      proc.on('error', (err) => {
        clearTimeout(startTimer);
        if (!settled) {
          settled = true;
          reject(new Error(`Failed to spawn Python (${this.pythonBin}): ${err.message}`));
        }
        this._rejectAll(err);
        this.proc = null;
        this.readyPromise = null;
      });

      proc.on('exit', (code, signal) => {
        clearTimeout(startTimer);
        const err = new Error(`Python worker exited (code=${code}, signal=${signal})`);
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

  async _rpc(payload, timeoutMs = 15_000) {
    await this.ensureStarted();
    const id = this.nextId++;
    return await new Promise((resolve, reject) => {
      const timer = setTimeout(() => {
        this.pending.delete(id);
        // Kill hung Python worker so it recovers cleanly on next call
        this.kill();
        reject(new Error(`Python spider call timed out after ${timeoutMs}ms`));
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

  async callSpider({ siteKey, scriptPath, ext = '', method, args = {}, timeoutMs = 15_000 }) {
    return this._rpc({ op: 'call', siteKey, scriptPath, ext, method, args }, timeoutMs);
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
