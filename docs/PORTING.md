# Porting a device

A new phone is data, not code. You need a profile, a symbol table, and a module pin for
its exact kernel release, then a real device run before claiming it verified.

## 1. Snapshot the device

Collect the exact kernel release, model, device, Android build, and kernel version:

```
adb shell uname -r
adb shell getprop ro.product.model
adb shell getprop ro.product.device
adb shell getprop ro.build.version.release
adb shell cat /proc/version
```

The profile is matched by exact `uname -r`. If several builds share a release, the
profile also needs a `version` substring to disambiguate.

## 2. Derive the profile and symbol table

From a user-supplied `vmlinux` (ELF64 aarch64 with `.symtab`) and optionally a kallsyms
dump:

```
python3 tools/port/port.py derive \
  --vmlinux /path/to/vmlinux \
  --release "$(adb shell uname -r)" \
  --model SM-XXXX \
  --id XXXX \
  --out-dir /tmp/port
```

This finds the timer, task, and cred allocation call sites from BL instructions, reads
symbol addresses from `.symtab` (or `--kallsyms`), applies the 6.1/6.12 layout defaults
(or `--layout layout.json`), and writes `<id>.profile` and `<id>.ko-syms.txt`.

`--paranoid-site` sets `site_paranoid` when it cannot be derived automatically.

## 3. Extract the KMI module

From the installed KernelSU-family manager APK:

```
python3 tools/port/port.py extract-module \
  --apk /path/to/manager.apk --out /tmp/port/libksud.so
```

Pass `--name` when the APK has several matching entries. The extracted module must be
pinned in `assets/module-hashes.txt` (SHA-256) before it can be loaded.

## 4. Union symbol tables

When several profiles share a release, merge their tables:

```
python3 tools/port/union-syms.py --out /tmp/port/merged.ko-syms.txt a.ko-syms.txt b.ko-syms.txt
```

All inputs must carry the same `kernel_release`; conflicting addresses are rejected.

## 5. Validate and apply

```
python3 tools/port/port.py validate --profile /tmp/port/XXXX.profile --syms /tmp/port/XXXX.ko-syms.txt
python3 tools/port/port.py apply --profile /tmp/port/XXXX.profile --syms /tmp/port/XXXX.ko-syms.txt --id XXXX --model SM-XXXX
```

`apply` copies the profile and syms into `assets/99491-profiles/` and `assets/syms/` and
appends the catalog entry to `assets/profiles.json`.

## 6. Refresh the manifest

```
python3 scripts/gen_manifest.py
python3 scripts/verify_assets.py
```

## 7. Verify on the device

Run the method on the device. A claim is verified only after:

- `su -c id` returns `uid=0(root)` and `u:r:ksu:s0`
- `/proc/modules` shows `kernelsu` live
- SELinux is back to Enforcing

Until then the profile stays unverified and the app warns. Record the outcome in the
ledger; do not set `verified` from a static derivation alone.

## Notes

- The 99491 path is gated to the profile release (`endgame99491.c` checks `uname -r`).
- The 98260 path uses the exact `uname -r` profile match.
- KernelSU-family modules are GPL-3.0; keep source links, build instructions, and the
  SHA-256 pin in `THIRD_PARTY_NOTICES.md` and `assets/module-hashes.txt`.
