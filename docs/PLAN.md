# WeBack (weback) Plan

Status: phase 2 transport merged; phase 3 orchestration in progress. Reference app: S26 (`jonrazta89/1Root-S26` tag `v2.2`)
(`com.one.root`, versionName 2.2, versionCode 38). This document is the durable plan for
rebuilding that app "same capability, but better".

## 1. What the S26 reference app does

### 1.1 Exploit A: CVE-2026-98260 (posix CPU timer UAF after failed execve)

Bug: a non-leader thread calls `execve()`. On failure, `de_thread()` / `exec_mmap()` has
already unlinked the thread's pid, but `exit_itimers()` frees the `k_itimer` object without
unlinking its `it.cpu.node` from the task's `posix_cputimers` timerqueue. When the parent
reaps the zombie, `release_task() -> __exit_signal() -> posix_cpu_timers_exit() ->
cleanup_timerqueue() -> timerqueue_del() -> rb_erase()` erases a stale node living in a
freed slab page. Reclaiming that page with attacker data turns the erase into a controlled
write (fake rb-node: parent = node address, left = target).

Engines in the S26 reference tree:

- `src/exp.c`: fake-cred variant. Calibrates the linear-map base from kmem trace events,
  spawns a CLONE_VM helper, leaks its `task_struct`, triggers the exec/de_thread/SIGKILL
  race with 2048 CPU timers (victim at index 1024), waits for the RCU free of the victim
  order-1 slab, reclaims it with an 8 KiB AF_UNIX write carrying a fake cred, reaps the
  zombie so `cleanup_timerqueue()` writes the fake cred pointer into `H->cred`, repeats
  with a zero erase to repair uid. Helper only calls `getuid()/geteuid()` (fake cred has
  `security = NULL`).
- `src/uid0.c`: real-cred zero-write variant (the A55/S26U path). The exec'd child's
  private cred is leaked from the kmem trace, then the stale-node erase writes
  `[cred + cred_uid_off] = 0` (`cred_uid_off` is 8 on 6.12, 4 on 6.1). Child calls
  `setuid(0)` (kuid == old uid, no CAP_SETUID needed) and `execve("/system/bin/sh")`,
  yielding uid 0 in `u:r:shell:s0`. Samsung Defex PED bypass: the exec is stalled in
  `de_thread()` via ptrace, `bprm->cred` is zeroed at uid/gid and euid/egid, and
  `creds_fast_hash[tgid] + KASLR slide` is cleared so the post-exec check whitelists root.
- `app/native/cve98260.c` (3820 lines, linked into `libmagicroot.so`): KernelSU endgame.
  Same primitive appends three writes: `selinux_state - 7` (permissive), `cred + 0x40`
  (`cap_effective`, bit 16), `cred + 8` (loader uid/gid, `setfsuid(0)`). The exec'd child
  loads a patched `kernelsu.ko` (`finit_module` / `init_module`, `allow_shell=1`) and
  `run.sh` / `root_stage.sh` install `ksud`, set KernelSU features, restore enforcing.

Constraints: process must run as Android `shell` (uid 2000) for tracefs and
`/proc/slabinfo`; exact `uname -r` profile match; KASLR slide calibrated at runtime from
the kmem trace call-site; one victim per boot; a missed plant parks a zombie (`PARKED=1`)
and the same boot must not rerun or clean it.

### 1.2 Exploit B: CVE-2026-99491 (Wacom HID UAF)

Bug: on the Samsung S26 kernel the Wacom HID / vendor input-booster teardown leaves a
dangling `shared->touch_input` (`input_dev` freed while still referenced). The exploit
creates UHID devices (a minimal touch device with no EV_KEY/EV_ABS so the input-booster
does not pin it, plus a pad) to reclaim the freed `input_dev` with a fake one. Injecting
input events then makes the input core write into fake `input_dev` fields (`evbit`,
`swbit`, `swstate`, `num`, `max`, `vals` at fixed offsets), which yields a controlled
32-bit write (zero or fixed word) to an arbitrary address.

Engine in the S26 reference tree:

- `poc/99491/src/exp.c` (2426 lines): spray setup (AF_UNIX socket pairs), slide leak from
  the `input_allocate_device` kmalloc record (bytes_req 1592), `kcmp(KCMP_VM)` hold
  (`hold.c`) to freeze the victim inside `exec_mmap()`, then patch `bprm->cred` (uid/gid,
  euid/egid, caps) while the exec is frozen.
- `poc/99491/src/endgame_s26u.c` (1226 lines): fail-closed unless `uname -r` matches the
  pinned build, a KernelSU manager is installed, and the module SHA-256 matches the pinned
  OneSU image. Patches the module with `ko_patch.c` (vermagic, kallsyms VAs from the pinned
  `ko-syms` table, `track_throne -> init_cred`), victim child loads it with
  `finit_module(..., "allow_shell=1")`, GRANT_ROOT via the KernelSU reboot magic, then
  installs `ksud`, saves/restores the feature config and verifies `su`.
- Profiles: `app/assets/99491-profiles/<BUILD>.profile` (release, call-site/global
  addresses, struct offsets) plus a matching `.ko-syms.txt`; module variants
  `99491_ksu_module.bin` (6.12/6.6) and `99491_ksu_module_6.1.bin` (rebuilt OneSU module
  with the RKP far-jump patch in `poc/99491/patches/onesu-rkp-far-jump.patch`).

### 1.3 App architecture (as-is)

- One Android app module `app`, namespace `com.one.root`, Kotlin + JetBrains Compose
  Multiplatform 1.12.0 (runtime, foundation, ui, ui-graphics, animation), AndroidX
  core-ktx 1.19.0 / activity-compose 1.13.0, kotlinx-coroutines-android 1.10.2, Shizuku
  13.1.5 (api, aidl, shared, provider). 12 Gradle `implementation` lines.
- `MainActivity.kt` is 93 KB (~1800 lines): every screen, dialog and picker in one file.
  `ExploitController` is a singleton object (844 lines) holding StateFlows for logs, busy,
  outcome, Shizuku status, managers, selection, toggles. `JobState` is a mutex; `JobService`
  is a foreground service with a PARTIAL_WAKE_LOCK (8 h). `SuManagers` detects installed
  KernelSU/OneSU forks by `libksud.so` presence and stores the selection in SharedPreferences.
  `Theme.kt` is 22 KB.
- Native payloads: `libmagicroot.so` (cve98260.c + ko_patch.c), `magicroot` launcher
  (launcher.c, dlopen + `ksu_wait` handshake), `uid0` (A55), static `s26u_99491` (99491
  engine + hold + endgame + ko_patch). `ko_patch.c` (1186 lines) rewrites an ELF `.ko`:
  symbol relocation by KASLR slide, vermagic, manager appid, noenforce, track_throne.
- Assets: 5 shell scripts (`run.sh`, `run_99491.sh`, `run_a55.sh`, `root_stage.sh`,
  `clean.sh`), ~40 `99491-profiles/*.profile` + per-profile `.ko-syms.txt`, ~60
  `ko-syms-*.txt` tables, 2 module bins, 8 `ksu-ko/*_kernelsu.ko` modules (present in the
  release APK, untracked in git because `.gitignore` ignores `*.ko`), 2 base syms.
- Orchestration: Kotlin -> Shizuku shell (uid 2000) -> deploy assets to
  `/data/local/tmp/cve98260` -> `run.sh` dispatches by `CVE_EXPLOIT_MODE` (98260 default,
  99491 -> `run_99491.sh`). 98260 runs `magicroot` -> `libmagicroot.so`; 99491 runs
  `s26u_99491`. Both endgames patch and load a KernelSU module, install `ksud`, then the
  app relaunches the manager and optionally soft-reboots via `ksud soft-reboot`.
- Build: Gradle wrapper 9.7.1, AGP 9.3.2, Kotlin 2.4.10, compileSdk 37, buildTools 37.0.0,
  minSdk 30, targetSdk 37, arm64-v8a only, NDK r28c in CI, API 30. Signed with a committed
  `app/debug.keystore` (PKCS12, password "android"). `isMinifyEnabled = false`,
  `isShrinkResources = false`. No tests.
- CI: 5 GitHub Actions workflows (`app-apk`, `adapt-device`, `adapt-port`, `adapt-a55`,
  `build-lkm`). The `Bots` GitHub account is billing-locked for Actions (per project wiki),
  so CI is not a reliable gate.
- Port automation: `docs/port-automation.md` describes `tools/port/port.py`,
  `port-manifest.json` and `union-syms.py`, but `tools/` is empty in v2.2 (the tool is
  missing from the repo). `scripts/adapt.py` (vmlinux based), `scripts/ko-syms.py`,
  `scripts/dump_device.sh` exist.
- Dependency inconsistency: `deps.lock` + `scripts/fetch-deps.sh` treat the 4 Shizuku jars
  as user-supplied local files verified by SHA-256, while `app/build.gradle.kts` resolves
  `dev.rikka.shizuku:*:13.1.5` from Maven Central.
- Release APK facts (v2.2, 21.3 MB): uncompressed dex 18.5 MB (`classes.dex` 12.78 MB +
  `classes2.dex` 5.74 MB, stored uncompressed), assets 6.26 MB uncompressed (1.93 MB
  compressed), 8 `ksu-ko` modules ~3.8 MB, `s26u_99491` 0.52 MB, module bins ~0.97 MB,
  `libmagicroot.so` 114 KB, `uid0` 79 KB. Minify is off, which explains most of the size.

### 1.4 Weak spots this rewrite should fix

1. Monolithic 93 KB UI file + singleton controller; no ViewModel, no lifecycle handling,
   no process-death recovery beyond JobState; zero unit/UI tests.
2. Two divergent endgame implementations (`run.sh` + `root_stage.sh` vs `endgame_s26u.c`)
   and duplicated profile matching (Kotlin `detectAutoProfile` vs the giant `case` in
   `run_99491.sh`), so behavior drifts between the two CVEs.
3. No integrity verification on the 98260 path (trusts whatever module the manager ships);
   the 99491 path pins SHA-256 but the 98260 path does not.
4. Manual deploy of every asset (2.6 MB, ~127 files) on every run; no manifest, no
   incremental staging, no dedupe (8 duplicate syms groups, ~80 KB wasted).
5. No precheck screen: kernel/model/Android/OneUI/tracefs/slabinfo/SELinux/boot_id are only
   discovered inside the run, not before it.
6. No persistent run journal: PARKED is a file in `/data/local/tmp`; the app does not show
   boot_id, last attempt, or why a rerun is refused.
7. Manual fallback between 98260 and 99491 (README says "try the alternative method");
   nothing automates a safe fallback after a failure.
8. APK bloat: R8 off (18.5 MB dex), 8 untracked kernel modules shipped in the release APK,
   every symbol table bundled even for unrelated devices.
9. Build/tooling gaps: `tools/port` missing, `deps.lock` contradicts Maven resolution,
   untracked binaries in releases, no local build script, CI locked on the `Bots` account.
10. Safety UX: disclaimer gate exists, but no explicit same-boot enforcement beyond the
    shell marker, no verified-profile proof on the picker beyond a badge.

## 2. What "better" means (design goals)

- G1 Clean architecture: small layered packages, ViewModel + immutable UI state, no
  93 KB file; pure Kotlin core module testable on the JVM.
- G2 One orchestration: a single engine contract for both CVEs, one shared KernelSU
  endgame, explicit state machine, boot-id journal, safe automatic fallback.
- G3 Leaner dependencies: AndroidX Compose + Material3 BOM instead of JetBrains Compose
  Multiplatform; Shizuku isolated behind a `ShellTransport` interface (Shizuku primary,
  optional local/adb fallback); R8 minify + resource shrink; deduped, lazily staged assets.
- G4 Trust and safety: SHA-256 manifest for every staged asset and module; precheck before
  run; refuse same-boot rerun after PARKED or an attempt; never clean/kill a parked
  launcher; exact profile match with model tie-break; unverified warnings.
- G5 Real tests: JVM unit tests for catalog/matcher/protocol/journal; host tests for
  `ko_patch` ELF rewriting; Python tests for port tooling; shell tests; Compose UI tests
  on the emulator (KVM available on this machine).
- G6 Reproducible assets and licensing: modules tracked or built from pinned source,
  SHA-256 pinned, SBOM/notices, single syms table per release, no untracked binaries in an
  APK, release signed with a real release keystore (not the debug one).
- G7 Port tooling shipped: `tools/port` derives a profile from boot.img + kallsyms,
  extracts the KMI module from a manager APK, builds a union syms table; adding a device
  is data plus a PR, not code.
- G8 UX: Material3, clear step progress, searchable profile picker with badges and
  mismatch warnings, live log with copy/share, run history, i18n, dark/light, accessible.

### 2.1 Why this is better than the S26 reference (comparison)

| Area | S26 reference v2.2 | WeBack |
|---|---|---|
| App shape | 93 KB MainActivity + singleton controller, no ViewModel | layered packages, ViewModel + immutable state, pure `:core` module |
| Orchestration | two divergent endgames (shell scripts vs C), duplicated matching | one engine contract, one shared KernelSU endgame, one catalog |
| Safety | 98260 trusts manager module, no precheck, PARKED file only | SHA-256 manifest + module pin on both paths, precheck, boot_id journal, safe fallback |
| Dependencies | JetBrains Compose Multiplatform, 12 impl lines, minify off | AndroidX Compose Material3, Shizuku behind transport, R8 on |
| Size | 21.3 MB APK, 18.5 MB dex uncompressed, 8 untracked modules | target <10 MB, deduped syms, lazy staging, tracked/pinned modules |
| Build/CI | CI billing-locked, `deps.lock` contradicts Maven, missing tools/port | local build gate, consistent deps, tools/port shipped |
| Tests | one source-string test | JVM, host C, Python, shell, Compose UI tests |
| Provenance | unknown module provenance admitted | pinned source/hash, notices, SBOM |

## 3. Target architecture

```
weback/
  app/                          Android app (Kotlin, Compose Material3)
    src/main/java/dev/bots/weback/
      WeBackApp.kt, MainActivity.kt
      ui/                       Compose screens, theme, dialogs
      domain/                   RunStateMachine, models
      data/                     ProfileCatalog, RunJournal, Prefs
      platform/                 ShizukuShellTransport, SuManagers, JobService
      engine/                   EngineRunner, EngineProtocol, AssetDeployer
    src/test/                   JVM unit tests
    src/androidTest/            Compose UI tests
  core/                         pure Kotlin/JVM module (catalog, protocol, journal logic)
    src/main/kotlin/...         ProfileCatalog, ProfileMatcher, EngineProtocol, RunStateMachine
    src/test/kotlin/...         fast JVM tests (no Android)
  native/                       C sources: engine98260.c, engine99491.c, endgame.c, ko_patch.c,
                                launcher.c, ksu_child.h; build script for arm64
  assets/                       profiles.json, syms/, modules/, scripts/
  tools/port/                   Python: derive, extract-module, union-syms, validate + tests
  scripts/                      build_apk.sh, fetch-deps.sh, verify_assets.py
  docs/                         PLAN.md, ARCHITECTURE.md, PORTING.md, SAFETY.md
  .github/workflows/            test.yml, build.yml, port.yml
```

Key contracts:

- Profile catalog: `assets/profiles.json` is the single source of truth, generated from the
  S26 reference `.profile` files + `ko-syms` metadata. Fields: `id`, `models`, `release`
  (`uname -r`), `android`, `oneui`, `beta`, `verified`, `methods` (`98260`, `99491`),
  `syms`, `module`. Kotlin and shell both read the same data; the giant `case` in
  `run_99491.sh` and `detectAutoProfile` are deleted.
- Matcher: exact `uname -r`; if a release is shared by several models (e.g.
  `6.1.162-android14-11` for SM-A556E and SM-S926B), tie-break on `ro.product.model` /
  `ro.product.device`; deterministic order; unknown -> null with a reason string.
- Shell transport: `interface ShellTransport { suspend fun exec(cmd: String): ShellResult;
  fun stream(cmd: String): Flow<String> }`. `ShizukuShellTransport` wraps
  `IShizukuService.newProcess` (Shizuku 13.1.5) with cancellation and timeouts;
  `LocalShellTransport` is a fallback when the app itself runs as uid 2000/0.
- Engine protocol: stable line contract (`DONE`, `PARKED=1`, `FAIL=<reason>`,
  `KSU_CHAIN_OK`, `KSU_CHAIN_HELD`, `KSU_CHAIN_FAIL`, progress lines). Kotlin parses it;
  no grep-polling of `run.log` inside the shell script.
- Run state machine: `Idle -> Precheck -> Deploy -> Running -> Rooted | Parked | Failed ->
  Clean`. Persisted journal (boot_id, profile id, method, outcome, timestamps) in app
  storage, plus the on-device `/data/local/tmp` marker for the native side.
- Safety invariants: one victim per boot (refuse same-boot rerun after PARKED or an
  attempt); SHA-256 verify before loading a module; never clean while parked; never kill
  a parked launcher; fallback 98260 -> 99491 only when the previous attempt is not PARKED.

## 4. Phases and tasks

Each task is small enough to land as one commit; every code task starts with a failing
test. Paths are exact.

### Phase 0: scaffold (this PR)

- T0.1 Repo `Bots/weback`, `README.md`, `docs/PLAN.md`, `.gitignore`, `LICENSE` (MIT),
  Serena `.serena/project.yml` + `.serena/memories/`. (done in this PR)
- T0.2 Gradle: wrapper 9.7.1, `settings.gradle.kts` (`:app`, `:core`),
  `app/build.gradle.kts` (AndroidX Compose BOM 2024.09.02 or current, Material3,
  lifecycle-viewmodel-compose, activity-compose, Shizuku 13.1.5, minSdk 30, compileSdk 37,
  targetSdk 37, R8 on for release). `local.properties` gitignored.
  Test: `./gradlew :app:assembleDebug`; verify APK exists.
- T0.3 `scripts/build_apk.sh` local build (SDK 37 + build-tools 37.0.0 + NDK r28c install
  steps) and `.github/workflows/test.yml` (JVM tests + assembleDebug) on Forgejo runner or
  local; note the `Bots` Actions billing lock.
- T0.4 Emulator smoke: create `dev34`/`dev37` AVD (KVM available), install debug APK,
  launch, screenshot. Test: `adb shell pidof dev.bots.weback` non-empty.

### Phase 1: profile catalog + matcher (pure Kotlin, fast tests)

- T1.1 `tools/catalog/gen_catalog.py`: read S26 reference `99491-profiles/*.profile`,
  `app/assets/ko-syms-*.txt`, `src/kernel_profile.h` entries; emit `assets/profiles.json`.
  Test: `pytest tools/catalog/test_gen_catalog.py`; assert every S26 reference profile is
  represented and no duplicates.
- T1.2 `core/src/main/kotlin/.../ProfileCatalog.kt` + `ProfileMatcher.kt`: parse JSON,
  match by `uname -r`, model tie-break, reason codes.
  Test: `./gradlew :core:test` (fixtures: S948U, S926B/A556E shared release, unknown).
- T1.3 Replace Kotlin `detectAutoProfile` and shell `pick_profile` with catalog lookup;
  delete the 40-line `case` fallback. Test: matcher returns the same profile the S26 reference
  case would for every fixture.

### Phase 2: transport + deploy manifest

- T2.1 `platform/ShellTransport.kt`, `ShizukuShellTransport.kt`,
  `LocalShellTransport.kt`. Test: JVM fake transport + emulator `newProcess` smoke.
- T2.2 `scripts/gen_manifest.py` -> `assets/manifest.json` (sha256 + size per asset);
  `engine/AssetDeployer.kt`: stage only what the chosen profile/method needs, tmp+rename
  atomically, verify sha256 on device, skip unchanged. Test: JVM plan tests (asset set for
  98260 vs 99491), emulator deploy test.
- T2.3 Dedupe syms: canonical `syms/<release>.txt`, profiles reference it; remove the 8
  duplicate groups (~80 KB). Test: `scripts/verify_assets.py` asserts unique hashes and
  manifest coverage.

### Phase 3: orchestration + journal + precheck

- T3.1 `core/.../RunStateMachine.kt` + `data/RunJournal.kt`: transitions, boot_id check,
  refuse same-boot rerun after PARKED/attempt, clean-only-when-safe. Test: JVM state tests
  (parked rerun, fallback, clean refusal, process death reload).
- T3.2 `engine/Precheck.kt`: uname -r, model, Android SDK, OneUI, tracefs/tracing_on,
  `/proc/slabinfo` readable, SELinux enforcing, boot_id, installed manager, Shizuku.
  Test: JVM parser tests + emulator precheck output.
- T3.3 `core/.../EngineProtocol.kt`: parse DONE / PARKED=1 / FAIL= / KSU_CHAIN_* / progress
  into structured `LogEntry`s with timestamp, level, source. Test: JVM protocol fixtures.
- T3.4 `engine/EngineRunner.kt`: method selection from profile, env contract
  (`CVE_KSU_MANAGER`, appid, lib, `CVE98260_RELEASE`, `CVE_EXPLOIT_MODE`), run through
  transport, parse, update state, relaunch manager, optional soft reboot, safe fallback.
  Test: JVM with a fake engine script that prints DONE/PARKED/FAIL; emulator integration.
- T3.5 `engine/SuManagers.kt` port: detect installed KernelSU/OneSU forks by `libksud.so`
  (native dir or APK zip), picker, disable-modules and auto-soft-reboot prefs. Test: JVM
  zip/package fixtures.

### Phase 4: UI (Compose Material3)

- T4.1 Theme (dark/light, AMOLED-friendly), typography, strings (en; optional zh/ru/vi
  from the S26 reference), `MainActivity` + `WeBackApp` + ViewModel wiring.
- T4.2 RootScreen: device/profile header (kernel, model, build, Android, OneUI, boot_id),
  Shizuku card, manager card, profile card (auto match + picker), method selector,
  deploy/run/clean buttons with progress, outcome banner.
- T4.3 ProfilePicker: search, family grouping, tablets, badges (NEW / verified / unverified
  / methods), mismatch warning dialog, scroll-to-accept disclaimer.
- T4.4 ConsoleScreen: live log with filter, copy, share/export (FileProvider or SAF), run
  history; InfoScreen: credits, licenses, links, version.
- T4.5 UI tests: `./gradlew :app:connectedDebugAndroidTest` on emulator (disclaimer gate,
  picker selection, button states, outcome dialogs, copy log).

### Phase 5: native/assets consolidation

- T5.1 Keep the S26 reference C engines initially (98260 + 99491) behind one CLI contract;
  build both from source locally/CI with NDK r28c; track or build the 8 `ksu-ko` modules
  from pinned OneSU source (RKP far-jump patch), pin SHA-256 in the manifest.
  Test: `native/build.sh` + `sha256sum` check; host `ko_patch` tests against a fixture ELF.
- T5.2 Unify the endgame: one shared module for KernelSU patch + load + GRANT_ROOT + ksud
  install + feature policy, replacing `run.sh`/`root_stage.sh` + `endgame_s26u.c`
  duplication. Test: `pytest` for the su-request policy (port of the S26 reference test) + host
  ELF tests.
- T5.3 R8 minify + `shrinkResources` (release), strip native binaries, size budget
  (<10 MB APK), APK content assertions in CI. Test: `./gradlew :app:assembleRelease` +
  `scripts/verify_assets.py --apk`.
- T5.4 Safety pins: module SHA-256 verified in both paths (not just 99491); fail closed on
  mismatch. Test: host test with a corrupted module.

### Phase 6: port tooling, docs, release

- T6.1 `tools/port/port.py` + `port-manifest.json` + `union-syms.py` + tests: derive a
  profile from boot.img + kallsyms, extract the KMI module from a manager APK, union syms,
  validate, `--apply` appends to the catalog.
- T6.2 Docs: `ARCHITECTURE.md`, `PORTING.md`, `SAFETY.md`, `THIRD_PARTY_NOTICES.md`, SBOM,
  README usage and warnings.
- T6.3 Release workflow: build APK, sign with a release keystore (not the debug keystore in
  the repo), SHA-256, tag/release on GitHub and/or Forgejo.
- T6.4 Final verification: emulator UI/build; SM-S948U on-device run if available; record
  verified flags only after real evidence.

## 5. Tests and validation

- JVM: `./gradlew :core:test :app:testDebugUnitTest`
- Android UI/instrumented: `./gradlew :app:connectedDebugAndroidTest` (emulator, KVM)
- Python tooling: `python3 -m pytest tools/ tests/`
- Shell: `shellcheck scripts/*.sh assets/scripts/*.sh` + `pytest tests/shell/`
- Host C: `make -C native test` (ko_patch ELF fixture, protocol parsing)
- Assets: `python3 scripts/verify_assets.py` (sha256 manifest, dedupe, size budget)
- Emulator smoke: install, launch, fake engine run (DONE/PARKED/FAIL), screenshots
- Device (only if available): SM-S948U real run for the verified profile

## 6. Risks, tradeoffs, open questions

- Real-device proof is the only proof for the exploit; the emulator can verify build, UI,
  staging and protocol, not the kernel exploit. The SM-S948U is available per the user;
  its exact build/Android/OneUI still needs to be recorded for the verified profile.
- Full clean-room rewrite (user decision): app, engines, and port tooling are rewritten.
  Keep the S26 reference binaries as an oracle during bring-up and verify each
  rewritten engine on the SM-S948U before setting `verified`.
- Shizuku cannot be removed for an unrooted uid 2000 shell; it can only be isolated behind
  a transport interface with an optional local fallback.
- KernelSU modules are GPL-3.0; bundling them requires source availability/notices. The
  S26 reference `THIRD_PARTY_NOTICES.md` admits some provenance is unknown; this rewrite should
  pin and document exact sources.
- Toolchain: SDK 37 + build-tools 37.0.0 + NDK r28c are not installed on this machine
  (only android-34/build-tools 34.0.0, JDK 17 at ~/opt/jdk17, Gradle 8.9 at ~/opt); needs
  downloads (~1-2 GB) and 51 GB free disk.
- CI: `Bots` GitHub Actions is billing-locked; Forgejo runner exists for botsmith only.
  Local build script is the reliable gate; CI can be added later.
- The S26 reference `tools/port` is missing from v2.2 even though docs describe it; port automation
  must be rebuilt from `docs/port-automation.md` + `scripts/adapt.py`.
- `deps.lock` (user-supplied Shizuku jars) contradicts Maven resolution; pick one (Maven
  is simpler; keep deps.lock only for binary assets).
- One victim per boot; 98260 has ~7% readback miss and PARKED states; reliability is a
  hardware property, not something the app can fix.

### Decisions so far (user answers)

1. Scope: full clean-room rewrite of app, native engines, and port tooling (S26 reference
   binaries kept only as an oracle during bring-up).
2. Test device: SM-S948U is available for on-device verification (build/Android/OneUI to
   be recorded).
3. Dependencies: still open (AndroidX Compose Material3 + Shizuku isolated vs JetBrains
   Compose Multiplatform; local/adb fallback).
4. Repo/host: current `Bots/weback` public at `/home/bots/Work/weback`; still open
   if the user wants Forgejo/private/another name.
5. CI: still open (local build script + Forgejo mirror vs GitHub Actions on the
   billing-locked `Bots` account).

## 7. GitHub ToS/AUP compliance (do not get banned)

GitHub's Active Malware or Exploits policy explicitly allows dual-use content and posting
exploits "for research into vulnerabilities, malware, or exploits" with educational value;
it only restricts content in rare widespread-abuse cases (usually behind authentication).
Our posture:

- Dual-use local tool, not attack infrastructure/C2/malware CDN; run only on devices you
  own or have permission to test; disclaimer and no-warranty kept in README/docs.
- Not "unlawful or promotes unlawful activities": user-owned devices, research/testing
  framing, no unauthorized access instructions.
- IP: our code MIT with the S26 reference copyright/credits kept; KernelSU modules GPL-3.0 with pinned
  source links, hashes, build instructions and `THIRD_PARTY_NOTICES.md`; no proprietary
  firmware images committed (port tooling takes a user-supplied `boot.img`); Samsung/Google
  trademarks disclaimed, no affiliation.
- No license-key bypass: root is local privilege escalation, not product licensing key
  generation.
- Export/trade controls: user responsibility; SHA-256 and ELF patching are not encryption
  software.
- Compliance notes live in `docs/SAFETY.md`, `THIRD_PARTY_NOTICES.md`, and `SECURITY.md`;
  keep them updated whenever binaries or modules land.
