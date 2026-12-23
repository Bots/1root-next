#!/usr/bin/env bash
# Build, verify, sign, and optionally publish a release APK.
#
# The release keystore is supplied through the environment and never committed:
#   KEYSTORE, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD
# Optional:
#   TAG=v0.1.0   create a GitHub release with the signed APK and its SHA-256
#   --unsigned   verify the unsigned APK only (no keystore required)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

export JAVA_HOME="${JAVA_HOME:-$HOME/opt/jdk17}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export PATH="$JAVA_HOME/bin:$PATH"

APKSIGNER="${APKSIGNER:-$ANDROID_HOME/build-tools/37.0.0/apksigner}"
UNSIGNED="app/build/outputs/apk/release/app-release-unsigned.apk"
SIGNED="app/build/outputs/apk/release/app-release-signed.apk"

python3 scripts/gen_manifest.py --check
python3 scripts/verify_assets.py
./gradlew :app:assembleRelease --no-daemon
python3 scripts/verify_assets.py --apk "$UNSIGNED"

if [ "${1:-}" = "--unsigned" ]; then
    echo "[OK] unsigned APK verified: $UNSIGNED"
    exit 0
fi

if [ -z "${KEYSTORE:-}" ] || [ -z "${KEYSTORE_PASSWORD:-}" ] || \
   [ -z "${KEY_ALIAS:-}" ] || [ -z "${KEY_PASSWORD:-}" ]; then
    echo "[!!] KEYSTORE, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD must be set" >&2
    exit 1
fi

"$APKSIGNER" sign \
    --ks "$KEYSTORE" \
    --ks-pass "pass:$KEYSTORE_PASSWORD" \
    --ks-key-alias "$KEY_ALIAS" \
    --key-pass "pass:$KEY_PASSWORD" \
    --out "$SIGNED" \
    "$UNSIGNED"
"$APKSIGNER" verify --print-certs "$SIGNED"
sha256sum "$SIGNED" | tee "$SIGNED.sha256"
echo "[OK] signed APK: $SIGNED"

if [ -n "${TAG:-}" ]; then
    gh release create "$TAG" "$SIGNED" "$SIGNED.sha256" \
        --title "WeBack $TAG" \
        --notes "Signed release APK and SHA-256. Verify on a device you own; see docs/SAFETY.md."
fi
