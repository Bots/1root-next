# Framework test plan

WeBack is a framework for root access on multiple Android devices, using multiple
exploits, CVEs, and PoCs. This plan describes how the framework grows: add a method,
add a device, run it safely, record the result, and promote only confirmed claims.

## 1. Framework pieces

- `MethodSpec` / `MethodRegistry`: one record per exploit path. Fields: id, label, CVE,
  PoC, runner, required assets, notes. Current methods: 98260 (CVE-2026-98260, POSIX CPU
  timer UAF), 99491 (CVE-2026-99491, Wacom HID UAF), 98260-a55 (Defex-aware uid0 path),
  99491-s25 (Wacom HID compat path for family profiles), and 98260-s25 (POSIX timer
  compat path for family profiles).
- `DeviceTarget`: model, device, kernel release, kernel version, Android, SDK,
  fingerprint, profile id, boot id, manager package/appid/lib, Shizuku state, SELinux,
  tracefs, slabinfo, vendor protection flags (KDP/RKP/DEFEX on Samsung builds).
- `TestPlanner`: primary method first (verified method, then preferred, then first
  available); fallback methods require a fresh boot after a clean FAIL.
- `Preflight`: blocks on missing profile, manager, Shizuku grant, SELinux, tracefs, or
  slabinfo before a run starts.
- `OutcomeClassifier`: turns logs into `rooted`, `parked`, `failed`, or `unknown`.
- `VerificationPolicy`: promotes only when the latest run for the target/method is rooted.
- `TestLedger` / `TestLedgerCodec`: JSON records for every run.

## 2. Adding a method (exploit, CVE, PoC)

1. Write the PoC and runner under `assets/` or `native/`.
2. Search for public evidence that the method works on at least one device before
   advertising it. Record the evidence URL in the `MethodSpec`.
3. Add a `MethodSpec` to `MethodRegistry` with id, label, CVE, PoC, runner, asset
   requirements, and evidence.
4. Add any profile fields or symbol tables the method needs.
5. Add a framework test for the new method's planning and outcome markers.
6. Run on a device that owns the bug, record the ledger entry, and promote only after
   confirmation.

A method is data plus a runner, not a new app. Do not advertise a method without public
evidence or a confirmed run.

## 3. Adding a device (profile)

1. Record model, device, build number, fingerprint, Android, SDK, vendor OS version (if
   any), kernel release, and kernel version.
2. If a profile exists, confirm exact match. If not, port one from a user-supplied
   `boot.img` or `vmlinux`/kallsyms.
3. Add the profile to `assets/profiles.json` and its symbol table to `assets/syms/`.
4. Add the device to the test queue and run the planner's primary method first.
5. Record every outcome. Do not claim verified until the policy and manual confirmation
   agree.

## 4. What counts as verified

- Exact profile match: model, device, kernel release, kernel version.
- Run completed with ROOT DONE on a real device.
- `su -c id` returned `uid=0(root)` with `u:r:ksu:s0`.
- `/proc/modules` shows the kernelsu module live.
- SELinux is back to Enforcing after the run.
- The ledger entry has a log excerpt or note.
- The maintainer confirms. Local runs are tested; only seed entries in
  `assets/ledger.json` are claimed as verified by the app.

A second successful run on a fresh boot is stronger evidence before calling a profile
stable.

## 5. Pre-flight checklist

- [ ] Device is owned by the tester or explicitly allowed for testing.
- [ ] Back up important data; root is temporary and can panic or reboot the device.
- [ ] Record model, device, build number, fingerprint, Android, SDK, vendor OS version
      (if any).
- [ ] Record kernel release and kernel version from `/proc/version` and `uname -v`.
- [ ] Confirm the exact profile in the catalog. If no profile exists, port one first.
- [ ] Confirm an installed KernelSU-family manager (KernelSU, OneSU, or a fork) and its
      package, version, appid, lib.
- [ ] Confirm Shizuku is running and permission is granted (uid 2000 shell).
- [ ] Check tracefs, `/proc/slabinfo` readability, SELinux state, and boot_id.
- [ ] Note vendor protections (for example KDP, RKP, DEFEX on Samsung builds). If a vendor
      protection blocks credential writes, record the failure and do not claim root.

## 6. Run protocol

1. Fresh boot. Confirm boot_id.
2. Start Shizuku and grant permission.
3. Open WeBack, confirm profile match and selected method.
4. Tap ROOT (verified) or TEST ROOT (unverified).
5. Watch the log. Stop on PARKED=1; do not clean, kill, or rerun in the same boot.
6. On ROOT DONE, verify with `su -c id`, `getenforce`, and `/proc/modules`.
7. Record the ledger entry and share the ledger or log excerpt.
8. On FAIL, reboot before trying the alternate method or another profile.

## 7. Current queue

Device names and profiles below are current catalog data, not app scope.

### Tier 1: verified

- SM-S948U / S948USQS7BZL5 / 99491. Keep this as the reference claim.

### Tier 2: closest same-family profiles

| Profile | Models | Reference verified |
|---|---|---|
| S948USQU7ZZLC | SM-S948U, S948U1 | 98260, 99491 |
| S948USQU7ZZLF | SM-S948U, S948U1 | 98260, 99491 |
| S948BXXS7BZL3 | SM-S948B | 99491 |
| S948BXXU7ZZLC | SM-S948B | 99491 |
| S948BXXU7ZZLF | SM-S948B | 98260 |
| S948NKSU7ZZLF | SM-S948N | 98260 |

### Tier 3: other reference-verified profiles

| Profile | Models | Reference verified |
|---|---|---|
| S926BXXSJEZK1 | SM-S926B | 99491 |
| S942USQU7ZZLF | SM-S942U, S942U1 | 98260 |
| S947USQU7ZZLF | SM-S947U, S947U1 | 98260 |
| S942BXXS7BZL3 | SM-S942B | 98260 |
| F976BXXS5AZL5 | SM-F976B | 99491 |
| S741USQS4AZL3 | SM-S741U | 98260 |
| SM-A556E | SM-A556E | 98260 |
| SM-A566B | SM-A566B | 98260 |
| A566BXXUEDZJ1 | SM-A566B | 98260 |

### Tier 4: unverified profiles

Test 99491 first when present, else 98260. Record every outcome, including parked and
failed runs. Do not promote without the checklist in section 4.

### Tier 5: devices with no profile

Port a profile before testing:

1. Obtain the device's `boot.img` or `vmlinux`/kallsyms data for the exact build.
2. Derive offsets and call sites for the method.
3. Generate the profile and symbol table.
4. Add the profile to `assets/profiles.json` and the symbol table to `assets/syms/`.
5. Run on device and record the ledger entry.

## 8. Method notes

### 98260-a55 (Defex-aware)

- Runner `run_a55.sh`, mode `98260`. Uses the `uid0` payload with the Defex-aware
  exec-victim credential setup.
- Use on profiles that list this method; one victim per boot.

### 99491-s25 / 98260-s25 (compat)

- Runner `run.sh`, mode `99491` or `98260`. Family-specific catalog entries for family
  profiles; same engine as the generic methods.
- Use when a profile lists them as an experiment or fallback.

### 99491 (Wacom HID UAF)

- Needs profile file, matching `.ko-syms.txt`, and the pinned module bin.
- Runs as shell uid 2000, patches the KernelSU module, loads it, installs userspace.
- Verified on at least one profile (SM-S948U in current data). Prefer this method when a
  profile lists it.

### 98260 (POSIX CPU timer UAF)

- Needs `libmagicroot.so`, `magicroot`, bundled `ksu-ko` module, exact symbol table,
  manager appid and libksud path.
- More likely to park a zombie or panic. On SM-S948U two attempts panicked at plant5
  while 99491 succeeded.
- Use only when the profile lists it as verified or when testing it deliberately on a
  fresh boot.

## 9. App changes needed for easier testing

- Add a method selector so a tester can choose 98260 or 99491 instead of only the
  auto-selected method. The button should say TEST ROOT when the selected method is not
  verified for the current device.
- Add an export/share log action for diagnostics, alongside Share ledger.
- Show framework method labels and CVE/PoC identifiers in the UI.
