# WeBack

Samsung Galaxy root app rebuilt around the same two exploits as
[S26 reference app](https://github.com/jonrazta89/1Root-S26) v2.2, with a cleaner
architecture, fewer and leaner dependencies, unified orchestration, a verified profile
catalog, and real tests.

Status: verified on SM-S948U (S948USQS7BZL5, method 99491). Other models are experimental
and tracked in the test ledger; see [`docs/SCOPE.md`](docs/SCOPE.md). Gradle 9.7.1 / AGP
9.3.2 / Kotlin 2.4.10, pure JVM core (catalog, protocol, run policy, precheck, journal),
Shizuku transport, manager detection, device snapshot, and a Compose Material3 app. The
full analysis and plan live in [`docs/PLAN.md`](docs/PLAN.md).

## What it does

- **CVE-2026-98260**: posix CPU timer use-after-free after a failed `execve()` (KernelSU
  endgame path, `uid 0` loader).
- **CVE-2026-99491**: Wacom HID `input_dev` use-after-free (fake input_dev write, frozen
  `exec_mmap` window, KernelSU endgame path).

Both paths need an installed KernelSU/OneSU manager and a shell uid 2000 process (Shizuku
on an unrooted device). Root is not persistent across reboot. One victim per boot.

## Why this is better than the S26 reference app

- One orchestration and one shared KernelSU endgame instead of two divergent ones
  (`run.sh`/`root_stage.sh` vs `endgame_s26u.c`); one line protocol, one `ko_patch`.
- One profile catalog (`profiles.json`) consumed by Kotlin and shell, replacing the
  duplicated `detectAutoProfile` + giant shell `case`; exact match with model tie-break.
- Safety: SHA-256 manifest for every staged asset and module on both paths (the S26 reference
  98260 path trusts whatever module the manager ships), precheck before run, boot_id journal,
  refuse same-boot rerun after PARKED, never clean a parked launcher.
- Leaner: AndroidX Compose + Material3 instead of JetBrains Compose Multiplatform, Shizuku
  isolated behind a transport, R8 minify/shrink, deduped syms, lazy staging. The S26 reference APK
  is 21.3 MB with 18.5 MB uncompressed dex and minify off.
- Reproducible: modules built from pinned source or tracked with SHA-256, no untracked
  binaries in the APK, consistent dependency resolution (the S26 reference `deps.lock` contradicts
  Maven resolution).
- Tested: JVM, host C, Python, shell, and Compose UI tests on the emulator (the S26 reference has
  one source-string test).
- Port tooling shipped in `tools/port` (S26 reference v2.2 has an empty `tools/` directory).

## Safety and intended use

Dual-use security research tool, run locally on devices you own or have explicit permission
to test. Not an attack service, C2, or malware CDN. No warranty; exploits can panic,
bootloop, or lose data, so back up first. Profiles are matched by exact `uname -r` (and
model when a release is shared). A missed plant parks a zombie (`PARKED=1`); do not clean,
rerun, or reboot in the same boot.

No affiliation with Samsung, Google, KernelSU, or OneSU; trademarks belong to their owners.
No proprietary firmware images are redistributed; port tooling takes a user-supplied
`boot.img`. Bundled KernelSU modules stay GPL-3.0; see `docs/SAFETY.md` and
`THIRD_PARTY_NOTICES.md` for the full compliance notes.

## Layout (planned)

```
app/          Android app (Kotlin, Compose Material3)
core/         pure Kotlin/JVM catalog, protocol, state machine
native/       C engines + shared KernelSU endgame + ko_patch
assets/       profiles.json, syms/, modules/, scripts/
tools/port/   profile/module derivation tooling
docs/         PLAN.md, ARCHITECTURE.md, PORTING.md, SAFETY.md
```

## License and credits

MIT (see `LICENSE`). Credits: woshigenm, gsmchen, jonrazta89, and the OneSU /
KernelSU projects. Bundled KernelSU modules remain GPL-3.0; see `THIRD_PARTY_NOTICES.md`
when assets are added.
