#!/usr/bin/env bash
# Host test for assets/verify_module.sh: good hash, corrupted module, missing entry.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ASSETS="$ROOT/assets"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

D="$TMP"
mkdir -p "$TMP/ksu-ko"
cp "$ASSETS/module-hashes.txt" "$TMP/module-hashes.txt"
cp "$ASSETS/99491_ksu_module.bin" "$TMP/99491_ksu_module.bin"

. "$ASSETS/verify_module.sh"

# Good module passes.
verify_module_hash "$TMP/99491_ksu_module.bin" "$TMP/module-hashes.txt"

# Corrupted module fails closed.
printf 'x' >> "$TMP/99491_ksu_module.bin"
if verify_module_hash "$TMP/99491_ksu_module.bin" "$TMP/module-hashes.txt"; then
  echo "[!!] corrupted module passed" >&2
  exit 1
fi
echo "[OK] corrupted module rejected"

# Missing manifest entry fails closed.
cp "$ASSETS/99491_ksu_module.bin" "$TMP/unknown.bin"
if verify_module_hash "$TMP/unknown.bin" "$TMP/module-hashes.txt"; then
  echo "[!!] unknown module passed" >&2
  exit 1
fi
echo "[OK] unknown module rejected"

# Missing manifest fails closed.
if verify_module_hash "$TMP/99491_ksu_module.bin" "$TMP/nope.txt"; then
  echo "[!!] missing manifest passed" >&2
  exit 1
fi
echo "[OK] missing manifest rejected"

echo "[OK] module hash tests passed"
