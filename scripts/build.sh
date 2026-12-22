#!/usr/bin/env bash
# Local build gate for WeBack: core JVM tests + debug APK.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

export JAVA_HOME="${JAVA_HOME:-$HOME/opt/jdk17}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export PATH="$JAVA_HOME/bin:$PATH"

./gradlew :core:test :framework:test :app:testDebugUnitTest :app:assembleDebug --no-daemon
