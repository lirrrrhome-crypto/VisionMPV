#!/usr/bin/env node
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { CompanionStore, detectLanIPv4Addresses } from './config.mjs';
import { JsSpiderRunner } from './workers/js-runner.mjs';
import { PythonWorkerBridge } from './workers/py-bridge.mjs';
import { JvmWorkerBridge } from './workers/jvm-bridge.mjs';
import { SpiderManager } from './spider-manager.mjs';
import { createCompanionServer } from './server.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(__dirname, '../..');

export async function startCompanion(options = {}) {
  const dataDir = path.resolve(options.dataDir || process.env.VISION_COMPANION_DATA_DIR || path.join(ROOT_DIR, 'data'));
  const cacheDir = path.resolve(options.cacheDir || process.env.VISION_COMPANION_CACHE_DIR || path.join(ROOT_DIR, 'cache'));
  const workerJar = path.resolve(
    options.workerJar
      || process.env.VISION_COMPANION_JVM_JAR
      || path.join(ROOT_DIR, 'jvm-worker/build/libs/vision-jvm-worker.jar')
  );
  const pyWorkerScript = path.resolve(
    options.pyWorkerScript
      || path.join(ROOT_DIR, 'python-worker/worker.py')
  );
  const allowPrivateNet = Boolean(options.allowPrivateNet ?? (process.env.VISION_COMPANION_ALLOW_PRIVATE_NET === '1'));

  const store = new CompanionStore(dataDir);
  if (typeof options.lanShareEnabled === 'boolean') {
    store.setLanShare(options.lanShareEnabled);
  }
  const jsRunner = new JsSpiderRunner();
  const pyBridge = new PythonWorkerBridge({ workerScript: pyWorkerScript, allowPrivateNet });
  const jvmBridge = new JvmWorkerBridge({ workerJar, dataDir: path.join(dataDir, 'jvm'), allowPrivateNet });
  const manager = new SpiderManager({ store, cacheDir, jsRunner, pyBridge, jvmBridge, allowPrivateNet });
  const server = createCompanionServer({ store, manager });

  const port = options.port !== undefined ? options.port : store.state.port;
  const host = options.host || (store.state.lanShareEnabled ? '0.0.0.0' : '127.0.0.1');

  await new Promise((resolve, reject) => {
    server.once('error', reject);
    server.listen(port, host, resolve);
  });

  const actualPort = server.address().port;
  const close = async () => {
    server.closeAllConnections?.();
    await new Promise((r) => server.close(r));
    await Promise.allSettled([pyBridge.close(), jvmBridge.close()]);
  };

  return { server, store, manager, port: actualPort, host, token: store.getToken(), close };
}

const isMain = process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url);
if (isMain) {
  startCompanion()
    .then(({ port, host, token, store, close }) => {
      const lan = detectLanIPv4Addresses()[0]?.address;
      console.log('Vision Spider Companion (T4 Bridge v1) started');
      console.log(`  Control Panel : http://127.0.0.1:${port}/ui`);
      console.log(`  Local T4 URL  : http://127.0.0.1:${port}/config`);
      if (store.state.lanShareEnabled && lan) {
        console.log(`  LAN T4 URL    : http://${lan}:${port}/config (LAN sharing ON)`);
      } else {
        console.log(`  LAN Sharing   : OFF (listening on ${host})`);
      }
      console.log(`  Bridge Token  : ${token}`);

      const shutdown = async () => {
        await close();
        process.exit(0);
      };
      process.on('SIGINT', shutdown);
      process.on('SIGTERM', shutdown);
    })
    .catch((err) => {
      console.error('Failed to start Vision Spider Companion:', err);
      process.exit(1);
    });
}
