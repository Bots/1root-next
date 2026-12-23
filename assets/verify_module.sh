#!/system/bin/sh
# Verify a KernelSU module binary against assets/module-hashes.txt.
# Fail closed when the hash table or the expected entry is missing.
verify_module_hash() {
  file="$1"
  hashes="${2:-$D/module-hashes.txt}"
  rel="${3:-${file#$D/}}"
  if [ ! -r "$hashes" ]; then
    echo "FAIL=missing_module_hashes"
    return 1
  fi
  if ! command -v sha256sum >/dev/null 2>&1; then
    echo "FAIL=sha256sum_unavailable"
    return 1
  fi
  expected=$(awk -v p="$rel" '$2 == p { print $1; exit }' "$hashes")
  if [ -z "$expected" ]; then
    echo "FAIL=missing_module_hash ($rel)"
    return 1
  fi
  actual=$(sha256sum "$file" 2>/dev/null | awk '{print $1}')
  if [ "$actual" != "$expected" ]; then
    echo "FAIL=module_hash_mismatch ($rel)"
    return 1
  fi
  echo "[*] module sha256 ok ($rel)"
  return 0
}
