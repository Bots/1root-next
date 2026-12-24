# Rooting other phones

How to decide whether WeBack can root a phone, what to do next in every case, and what
work is needed to grow coverage beyond today's catalog. The porting mechanics live in
`PORTING.md`; this doc is the decision tree. Every branch ends in a concrete action.

## 1. What WeBack can root today

Two kernel bugs, both local, no bootloader unlock:

- **98260** (POSIX CPU timer UAF at exec): mainline bug, kernels 5.7+ before the fix
  ("exec: Cleanup POSIX timers right after de_thread()"). Works through Shizuku shell
  (uid 2000). Needs an exact per-build profile (symbols + struct layout).
- **99491** (Wacom HID UAF): needs the Wacom HID touchscreen driver plus the Samsung
  input booster, so in practice Samsung S Pen-class devices. Needs `/dev/uhid` writable
  by shell and a pinned module for 6.12/6.6/6.1.

Catalog at the time of writing: 43 profiles over 8 kernel releases
(5.15.197, 6.1.162, 6.6.77/118/127, 6.12.38/58/69), all Samsung models. 17 profiles are
derived but not yet verified on a real device.

## 2. Triage: a phone in your hand

Run these as shell (Shizuku or `adb shell`), then follow the verdict.

```
adb shell uname -r                          # exact kernel release
adb shell getprop ro.product.model          # model
adb shell test -r /proc/slabinfo && echo slabinfo-ok
adb shell test -w /sys/kernel/tracing/tracing_on && echo tracefs-ok
adb shell test -w /dev/uhid && echo uhid-ok
adb shell getenforce                        # must print Enforcing
```

Verdicts:

- **Kernel release matches a catalog profile** -> Do this: run ROOT NOW in WeBack on the
  device. Pass means the profile earns `verified: true`; fail means attach the log and
  fix the profile, do not rerun the same boot (one victim per boot).
- **Samsung model, release not in the catalog** -> Do this: follow `PORTING.md` steps
  1-7. You need the firmware `vmlinux` for that exact build, then `tools/port/port.py
  derive`, a module pin, and a real-device run before `verified`.
- **Non-Samsung model** -> Do this: the 99491 path is out (no Samsung input booster).
  The 98260 path applies in principle (mainline bug, 5.7+), but vendor sepolicy usually
  decides: if `slabinfo-ok` or `tracefs-ok` failed above, the shell cannot run the
  engine today. File the triage output (model, `uname -r`, which checks passed) and wait
  for the sepolicy work in section 4 before spending porting effort.
- **Kernel 5.6 or older, or the 98260 fix is in the build** -> Do this: nothing today.
  A third exploit is the only path; record the build in the candidate list.

## 3. Adding a supported phone (Samsung, new build)

Do this, in order (details in `PORTING.md`):

1. Snapshot the device (`uname -r`, model, device, Android build, `/proc/version`).
2. Get `vmlinux` for that exact build from the firmware image.
3. `python3 tools/port/port.py derive ...` -> profile + ko-syms table.
4. Extract and pin the KMI module (SHA-256 into `assets/module-hashes.txt`).
5. `validate`, `apply`, regenerate the manifest, run the Python tests.
6. Real-device run; only then set `verified`.

Note: `port.py` has layout defaults for the 6.1 and 6.12 families only. For 5.15 or 6.6
builds pass `--layout layout.json` with the measured offsets.

## 4. What breaks outside Samsung (open work)

- **Vendor sepolicy**: shell access to tracefs and `/proc/slabinfo` is a Samsung
  convenience, not a mainline guarantee. Do this: extend the precheck to name the exact
  failing requirement per device (it already reports tracefs, tracing_on, slabinfo,
  SELinux, manager, Shizuku), and collect triage output from non-Samsung devices before
  porting.
- **Module builds per kernel**: the pinned `ksu-ko` modules cover 6.12/6.6/6.1 Samsung
  kernels (RKP far-jump patch). Other vendors need modules built from the pinned
  KernelSU-family source for their kernel config. Do this: build one module per target
  kernel family, pin its SHA-256, test the load on a real device.
- **Layout tables**: only 6.1/6.12 defaults exist. Do this: measure offsets from
  `vmlinux` (DWRF5/pahole or the derive call sites) and ship a `layout.json` per family.
- **Profile distribution**: new profiles ship inside the APK today. Do this: publish
  derived profiles to the GitHub catalog (`framework` `GitHubSource` already fetches
  remote data) so users do not wait for an app release.
- **Verify the 17 unverified catalog builds**: they are data-only additions. Do this:
  get each device model, run once, record the ledger outcome.

## 5. Candidate list, in priority order

1. Unverified builds already in the catalog (cheapest wins; data exists, needs devices).
2. Samsung A/M-series on 6.1/6.6/6.12 not yet cataloged (same flow, highest odds).
3. Samsung Fold/Flip/Tab builds on 6.1/6.12 (two exist already, more are data-only).
4. Pixel devices on 6.12 (98260 only; sepolicy triage first).
5. Other vendors (Xiaomi, OnePlus, Nothing): only after the sepolicy and module work.

## 6. Verification bar (unchanged)

A phone counts as rooted only after, on the real device:

- `su -c id` returns `uid=0(root)` and `u:r:ksu:s0`
- `/proc/modules` shows `kernelsu` live
- SELinux is back to Enforcing

Until then a profile stays unverified and the app warns. Record every run in the ledger.
