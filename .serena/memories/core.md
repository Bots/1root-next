# WeBack core

Project: WeBack, device-agnostic Android root framework around the two CVEs (98260 POSIX CPU timer UAF, 99491 Wacom HID UAF).
Repo: `/home/bots/Work/weback`, remote `https://github.com/Bots/weback.git`, default branch `main`, PR-only.

## Source of truth

- `docs/PLAN.md`: full analysis of the two exploits, current architecture/dependencies, design goals, phases, tests, risks, decisions, compliance section. Read it before any implementation work.
- `docs/SAFETY.md`, `THIRD_PARTY_NOTICES.md`, `SECURITY.md`: dual-use/compliance posture (GitHub Active Malware or Exploits allows dual-use research content; keep disclaimers, GPL source links, no firmware redistribution).
- Source checkout (scratch, volatile): `/home/bots/.hermes/cache/scratch/s26-reference` (tag v2.2). Re-clone if missing.

## Decisions (user answers)

- Full clean-room rewrite: app, native engines, and port tooling all rewritten; prebuilt binaries kept only as an oracle during bring-up.
- Test device SM-S948U (serial R5GYC5A6K5Y) attached: Android 17, display CP2A.260605.016.S948USQS7BZL5, kernel 6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k (release S948USQS7BZL5), Shizuku + me.weishu.kernelsu installed.
- UI/deps, repo host, and CI still open (see PLAN section 6); working default: AndroidX Compose Material3, public Bots/weback, local build script gate.

## Invariants

- One victim per boot. `PARKED=1` means a launcher holds a zombie: do not clean, rerun, or reboot in the same boot.
- Root is not persistent across reboot; a soft reboot via `ksud` restarts userspace.
- Profile match is exact `uname -r`; shared releases (e.g. `6.1.162-android14-11` for SM-A556E / SM-S926B) tie-break on `ro.product.model` / `ro.product.device`.
- Both exploit paths need a shell uid 2000 process (Shizuku on an unrooted device) and an installed KernelSU-family manager (KernelSU, OneSU, or a fork).
- KernelSU module SHA-256 pinned in `assets/module-hashes.txt` and verified by `assets/verify_module.sh` before load on both paths.
- Status: phases 0-4 largely landed through PR #33; T2.2 deploy manifest and T5.4 module SHA-256 pins landed; T5.1 native sources imported under native/ and build with NDK r28c (prebuilt binaries kept as oracle; rebuilt hashes differ); T5.2 endgame unification, T5.3 size budget, UI tests and phase 6 port tooling/release remain. App and docs are device agnostic: repo description updated, devices/builds/methods are profile/method data. Phase 1 catalog: assets/profiles.json 43 profiles (98260=43, 99491=39, verified=16), deduped syms + assets/syms/manifest.json, generator tools/catalog/gen_catalog.py.

## References

- Exploit file map: `mem:engine/overview`
- Planned stack and pinned versions: `mem:tech_stack`
- Commands that work on this machine: `mem:suggested_commands`
- Style and PR conventions: `mem:conventions`
- Definition of done: `mem:task_completion`
- Git/PR flow and remotes: `mem:workflow/git_and_prs`
- Toolchain gaps and environment quirks: `mem:workflow/environment`
- Safety UX rules: `mem:product/ux_rules`
