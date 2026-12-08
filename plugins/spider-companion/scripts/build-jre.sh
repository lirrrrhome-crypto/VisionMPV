#!/usr/bin/env bash
# Creates a minimal custom JRE (~45-55 MiB) via jlink for optional standalone desktop packaging.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
OUT_DIR="${1:-$ROOT_DIR/dist/jre-minimal}"

if ! command -v jlink >/dev/null 2>&1; then
  echo "Error: jlink not found in PATH. Install JDK 17+ first." >&2
  exit 1
fi

rm -rf "$OUT_DIR"
mkdir -p "$(dirname "$OUT_DIR")"

jlink \
  --add-modules java.base,java.logging,java.net.http,java.sql,java.xml,jdk.crypto.ec,jdk.unsupported \
  --strip-debug \
  --no-man-pages \
  --no-header-files \
  --compress=2 \
  --output "$OUT_DIR"

echo "Minimal JRE created at: $OUT_DIR"
du -sh "$OUT_DIR"
