# Suggested commands

Run from `/home/bots/Work/weback` unless noted.

- Serena memory check: `serena memories check`
- Gradle (once the Gradle project exists):
  `JAVA_HOME=~/opt/jdk17 ANDROID_HOME=~/Android/Sdk PATH=~/opt/jdk17/bin:~/opt/gradle-8.9/bin:$PATH ./gradlew :app:assembleDebug`
- JVM tests: `./gradlew :core:test :app:testDebugUnitTest`
- Android instrumented tests (emulator, KVM): `./gradlew :app:connectedDebugAndroidTest`
- Python tests: `python3 -m pytest tools/ tests/`
- Asset check: `python3 scripts/verify_assets.py`
- SDK install (needed for SDK 37): `~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=$ANDROID_HOME "platforms;android-37.0" "build-tools;37.0.0" "platform-tools"`
- adb: `~/Android/Sdk/platform-tools/adb` (not on PATH by default)
- Emulator AVDs: export `ANDROID_AVD_HOME=$HOME/.config/.android/avd` (XDG_CONFIG_HOME trap)
- gh: active account `Bots`; `gh pr create --base main --head <branch>`; merge `gh pr merge --squash --delete-branch`
- Source checkout (optional oracle): `git clone --depth 1 --branch v2.2 https://github.com/jonrazta89/1Root-S26.git`
