#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

echo "[1/2] Installing Node.js gateway dependencies..."
(cd "$ROOT_DIR" && npm install --no-audit --no-fund)

echo "[2/2] Building JVM worker (vision-jvm-worker.jar & vision-catvod-sdk.jar)..."
(cd "$ROOT_DIR/jvm-worker" && ./gradlew fatJar sdkJar --no-daemon)

echo "Build complete:"
ls -lh "$ROOT_DIR/jvm-worker/build/libs/"
