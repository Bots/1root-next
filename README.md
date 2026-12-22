# 1Root Next

Samsung Galaxy root app rebuilt around the same two exploits as
[`jonrazta89/1Root-S26`](https://github.com/jonrazta89/1Root-S26) v2.2, with a cleaner
architecture, fewer and leaner dependencies, unified orchestration, a verified profile
catalog, and real tests.

Status: planning. The full analysis and plan live in [`docs/PLAN.md`](docs/PLAN.md).

## What it does

- **CVE-2026-98260**: posix CPU timer use-after-free after a failed `execve()` (KernelSU
  endgame path, `uid 0` loader).
- **CVE-2026-99491**: Wacom HID `input_dev` use-after-free (fake input_dev write, frozen
  `exec_mmap` window, KernelSU endgame path).

Both paths need an installed KernelSU/OneSU manager and a shell uid 2000 process (Shizuku
on an unrooted device). Root is not persistent across reboot. One victim per boot.

## Safety

Use at your own risk. Exploits can panic, bootloop, or lose data. Always back up first.
Profiles are matched by exact `uname -r` (and model when a release is shared). A missed
plant parks a zombie (`PARKED=1`); do not clean, rerun, or reboot in the same boot.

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

MIT (see `LICENSE`). Upstream credits: woshigenm, gsmchen, jonrazta89, and the OneSU /
KernelSU projects. Bundled KernelSU modules remain GPL-3.0; see `THIRD_PARTY_NOTICES.md`
when assets are added.
