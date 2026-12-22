# Exploit engines and S26 reference layout

S26 reference `jonrazta89/1Root-S26` v2.2 (`com.one.root`), clone at `/home/bots/.hermes/cache/scratch/s26-reference`.

## CVE-2026-98260 (posix CPU timer UAF after failed execve)

- Bug: failed non-leader `execve()` leaves `k_itimer` freed by `exit_itimers()` without `timerqueue_del`; parent reap runs `cleanup_timerqueue() -> rb_erase()` on the freed slab node, reclaim with fake rb-node -> controlled write.
- `src/exp.c`: fake-cred variant (2048 timers, victim 1024, AF_UNIX 8 KiB reclaim, helper only getuid/geteuid).
- `src/uid0.c`: real-cred zero-write, `setuid(0)` + `execve(/system/bin/sh)`, Defex PED bypass via `creds_fast_hash` clear; 6.1 A55 path.
- `app/native/cve98260.c` (3820 lines, in `libmagicroot.so`): KernelSU endgame (selinux_state-7, cap_effective, cred uid; exec'd child loads patched `kernelsu.ko` with `finit_module`/`init_module`, `allow_shell=1`).
- `app/native/launcher.c` (`magicroot`): dlopen dispatch + `ksu_wait` handshake (fd 3/4, `ksu_child.h`).
- `app/assets/run.sh`: deploy/orchestrate 98260, extract ksud from manager, cache, run launcher, poll run.log for `KSU_CHAIN_OK/HELD/FAIL`; `root_stage.sh` installs ksud as uid 0 and sets features.

## CVE-2026-99491 (Wacom HID UAF)

- Bug: Samsung Wacom HID / input-booster teardown leaves dangling `shared->touch_input` (`input_dev` freed while referenced); UHID fake touch/pad reclaims it; input-core writes into fake `input_dev` fields -> controlled 32-bit write (zero/fixed).
- `poc/99491/src/exp.c` (2426 lines): spray, slide leak from `input_allocate_device` kmalloc 1592, `kcmp(KCMP_VM)` hold (`hold.c`) freezing victim in `exec_mmap`, `bprm->cred` patch.
- `poc/99491/src/endgame_s26u.c` (1226 lines): fail-closed on exact `uname -r`, manager, module SHA-256; `ko_patch` (vermagic, kallsyms VAs, `track_throne -> init_cred`), load, GRANT_ROOT, ksud install, feature policy.
- `poc/99491/src/s26u_profile.h` / `s26u_runtime.h` / `s26u_constants.h`: runtime profile loader (`CVE99491_PROFILE`), offsets.
- `poc/99491/patches/onesu-rkp-far-jump.patch`: 6.1 module RKP far-jump veneer.

## S26 reference app layout

- `app/src/main/java/com/one/root/`: `MainActivity.kt` (93 KB, all UI), `ExploitController.kt` (844 lines, StateFlows + Shizuku `newProcess` + deploy), `SuManagers.kt` (detect libksud.so in native dir or APK zip), `JobService.kt` (foreground service + PARTIAL_WAKE_LOCK 8 h), `JobState.kt`, `ui/Theme.kt` (22 KB).
- `app/native/`: `cve98260.c`, `ko_patch.c` (1186 lines ELF rewriter), `launcher.c`, `ksu_child.h`, `build_native.sh`.
- `src/`: `exp.c`, `uid0.c`, `poc.c`, `kernel_profile.h` (1262 lines), `trace_ids.h`, `lifecycle.h`, `vuln_precheck.h`.
- `app/assets/`: 5 shell scripts, ~40 `99491-profiles/*.profile` + per-profile `.ko-syms.txt`, ~60 `ko-syms-*.txt`, 2 module bins, 8 `ksu-ko/*_kernelsu.ko` (in release APK, untracked because `.gitignore` has `*.ko`), `s26u_99491` 515 KB static, `uid0` 79 KB.
- `docs/port-automation.md` describes `tools/port/port.py` + `port-manifest.json` + `union-syms.py`, but `tools/` is empty in v2.2 (missing). `scripts/adapt.py` (vmlinux), `scripts/ko-syms.py`, `scripts/dump_device.sh` exist.
- `.github/workflows/`: `app-apk.yml`, `adapt-device.yml`, `adapt-port.yml`, `adapt-a55.yml`, `build-lkm.yml`.
- Tests: only `poc/99491/tests/test_su_request_policy.py` (source-string assertions).
