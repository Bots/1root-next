# Environment

- Host: Omarchy Linux (Wayland), home `/home/bots`, workspace `/home/bots/Work/1root-next`.
- JDK 17 at `~/opt/jdk17` (`JAVA_HOME` not set globally; export per command). Gradle 8.9 at `~/opt/gradle-8.9`; the project wrapper is 9.7.1 and downloads itself.
- Android SDK at `~/Android/Sdk`: only `platforms;android-34` and `build-tools;34.0.0` installed; NDK not installed. SDK 37 + build-tools 37.0.0 + NDK r28c need downloading.
- `/dev/kvm` readable/writable; disk 51 GB free on `/home` (90% used).
- adb at `~/Android/Sdk/platform-tools/adb`; no device attached at planning time. User's test phone is a Samsung SM-S948U (serial `R5GYC5A6K5Y`, per `void` wiki page).
- Terminal approval gate can time out (~5 min) with no response, even for read-only script execution; a timeout is not consent, do not retry the identical blocked command blind.
