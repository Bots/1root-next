# 1root-next core

Project: Samsung Galaxy root app rebuilt from `jonrazta89/1Root-S26` v2.2 (`com.one.root`).
Repo: `/home/bots/Work/1root-next`, remote `https://github.com/Bots/1root-next.git`, default branch `main`, PR-only.

## Source of truth

- `docs/PLAN.md`: full analysis of the two exploits, upstream architecture/dependencies, design goals, phases, tests, risks, decisions, compliance section. Read it before any implementation work.
- `docs/SAFETY.md`, `THIRD_PARTY_NOTICES.md`, `SECURITY.md`: dual-use/compliance posture (GitHub Active Malware or Exploits allows dual-use research content; keep disclaimers, GPL source links, no firmware redistribution).
- Upstream reference clone (scratch, volatile): `/home/bots/.hermes/cache/scratch/1root-src` (tag v2.2). Re-clone if missing.

## Decisions (user answers)

- Full clean-room rewrite: app, native engines, and port tooling all rewritten; upstream binaries kept only as a reference oracle during bring-up.
- Test device SM-S948U (serial R5GYC5A6K5Y) attached: Android 17, display CP2A.260605.016.S948USQS7BZL5, kernel 6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k (release S948USQS7BZL5, not in upstream v2.2 profiles), Shizuku + me.weishu.kernelsu installed.
- UI/deps, repo host, and CI still open (see PLAN section 6); working default: AndroidX Compose Material3, public Bots/1root-next, local build script gate.

## Invariants

- One victim per boot. `PARKED=1` means a launcher holds a zombie: do not clean, rerun, or reboot in the same boot.
- Root is not persistent across reboot; a soft reboot via `ksud` restarts userspace.
- Profile match is exact `uname -r`; shared releases (e.g. `6.1.162-android14-11` for SM-A556E / SM-S926B) tie-break on `ro.product.model` / `ro.product.device`.
- Both exploit paths need a shell uid 2000 process (Shizuku on an unrooted device) and an installed KernelSU/OneSU manager.
- KernelSU module SHA-256 must be pinned and verified before load (the 98260 path currently does not; fix it).
- Status: phase 0 scaffold on branch feat/phase0-gradle-core (Gradle 9.7.1 / AGP 9.3.2 / Kotlin 2.4.10, core catalog+protocol+run policy with JVM tests, minimal Compose Material3 app); core tests pass and debug APK runs on emulator AVD rootnext-test. Catalog, transport, engines, port tooling pending.

## References

- Exploit and upstream file map: `mem:engine/overview`
- Planned stack and pinned versions: `mem:tech_stack`
- Commands that work on this machine: `mem:suggested_commands`
- Style and PR conventions: `mem:conventions`
- Definition of done: `mem:task_completion`
- Git/PR flow and remotes: `mem:workflow/git_and_prs`
- Toolchain gaps and environment quirks: `mem:workflow/environment`
- Safety UX rules: `mem:product/ux_rules`
