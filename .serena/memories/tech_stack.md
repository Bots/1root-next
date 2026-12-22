# Tech stack (planned)

- Kotlin + AndroidX Compose (Material3 BOM), AndroidX lifecycle ViewModel, activity-compose, kotlinx-coroutines. AndroidX Compose replaces the S26 reference's JetBrains Compose Multiplatform 1.12.0 (runtime/foundation/ui/ui-graphics/animation).
- Shizuku 13.1.5 (`dev.rikka.shizuku:api`, `aidl`, `shared`, `provider`) isolated behind a `ShellTransport` interface; optional local/adb fallback.
- Gradle wrapper 9.7.1, AGP 9.3.2, Kotlin 2.4.10, compileSdk 37, buildTools 37.0.0, minSdk 30, targetSdk 37, JDK 17.
- Native C (arm64-v8a only), NDK r28c, API 30. Two exploit engines + shared KernelSU endgame + `ko_patch` ELF rewriter.
- Python 3 tooling (`tools/port`, `tools/catalog`) with pytest; shell scripts with shellcheck.
- Planned modules: `:app` (Android), `:core` (pure Kotlin/JVM, fast tests). Package `dev.bots.weback` (avoid Java keywords in package names).

## S26 reference facts worth remembering

- The S26 reference has 12 Gradle `implementation` lines; `isMinifyEnabled=false`, `isShrinkResources=false`.
- Release APK 21.3 MB: dex 18.5 MB uncompressed (12.78 + 5.74), assets 6.26 MB uncompressed (1.93 MB compressed), 8 `ksu-ko` modules ~3.8 MB, `s26u_99491` 0.52 MB.
- `deps.lock` + `scripts/fetch-deps.sh` treat Shizuku jars as user-supplied local files (SHA-256) while `app/build.gradle.kts` resolves them from Maven Central: inconsistent, pick one.
- Maven versions verified reachable 2026-12-21: AGP 9.3.2, Kotlin 2.4.10, Compose 1.12.0, Shizuku 13.1.5.
