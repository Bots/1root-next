# Environment

- Host: Omarchy Linux (Wayland), home `/home/bots`, workspace `/home/bots/Work/1root-next`.
- JDK 17 at `~/opt/jdk17` (`JAVA_HOME` not set globally; export per command). Gradle 8.9 at `~/opt/gradle-8.9`; the project wrapper is 9.7.1 and downloads itself.
- Android SDK at `~/Android/Sdk`: `platforms;android-37.0`, `build-tools;37.0.0`, `platform-tools` installed; NDK r28c still not installed. Emulator AVD `rootnext-test` (API 34 google_apis x86_64) exists; physical SM-S948U attached as `R5GYC5A6K5Y` (Android 17, kernel `6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k`, Shizuku + `me.weishu.kernelsu` installed).
- `/dev/kvm` readable/writable; disk 51 GB free on `/home` (90% used).
- adb at `~/Android/Sdk/platform-tools/adb`; use `-s emulator-5554` or `-s R5GYC5A6K5Y` because both are attached.
- Terminal approval gate can time out (~5 min) with no response, even for read-only script execution; a timeout is not consent, do not retry the identical blocked command blind.
