# Task completion

No test suite exists yet (planning phase); these become the gates as phases land.

- JVM tests: `./gradlew :core:test :app:testDebugUnitTest`
- Python tooling tests: `python3 -m pytest tools/ tests/`
- Asset manifest/dedupe/size: `python3 scripts/verify_assets.py`
- Android UI/instrumented tests on emulator (KVM available): `./gradlew :app:connectedDebugAndroidTest`
- Shell scripts: `shellcheck scripts/*.sh assets/scripts/*.sh`
- Host C tests: `make -C native test` (ko_patch ELF fixture, protocol parsing)
- APK build gate: `./gradlew :app:assembleDebug` (and `assembleRelease` once R8 is on)
- Real-device exploit proof is separate: only an on-device run (SM-S948U if available) sets `verified`.
