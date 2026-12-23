# CVE scope and device coverage

This document records what the two CVEs cover, what our catalog covers, and what is still
needed to reach other Android devices. Device coverage is data: a device is a profile
entry, not a hardcoded app scope.

## CVE-2026-98260 (POSIX CPU timer UAF)

- Class: Linux kernel local privilege escalation in POSIX CPU timer cleanup after a failed
  `execve()` in a non-leader thread.
- Upstream affected range: kernels from 5.7 up to the fixed stable releases 6.6.158,
  6.12.112, 6.18.54, 7.2.8 and 7.3-rc4.
- Vendor caveat: OEM kernels may carry a backport fix without changing the base version,
  so a kernel release alone is not proof of vulnerability. Check the build and security
  patch level.
- Scope: broad across Android devices because the bug is generic kernel code. The exploit
  still needs per-build offsets, symbol tables and a matching profile.
- Public reports include Samsung S26 Ultra, S24 Exynos (SM-S921B), S24 FE (SM-S721B), S24
  Ultra (SM-S9280), Tab A9 (SM-X115), and Tab S12 Ultra (SM-X940). The X940 report says
  the write primitive fires but Samsung KDP (a vendor protection) blocks the credential
  writes, so the exploit can reach the kernel primitive without reaching uid 0 on every
  device.

## CVE-2026-99491 (Wacom HID UAF)

- Class: Linux kernel Wacom HID use-after-free in `wacom_intuos_pad()` /
  `shared->touch_input` teardown.
- Scope: devices with the Wacom HID and vendor input-booster path. This is narrower than
  98260 because the bug lives in that driver path, not generic kernel code. Current public
  reports are on Samsung builds.
- The exploit needs a per-build profile (offsets, call sites, symbol table) and the
  pinned KernelSU module.
- Public reports include Samsung S26 Ultra (SM-S948U), S25/S26U ports, and other Samsung
  builds. Verified status is still per-build evidence.

## What our catalog currently covers

`assets/profiles.json` has 43 profiles across 30 distinct Samsung model names, from
S26/S26+/S26 Ultra to S25 Ultra, S24/S24+/S24 Ultra/S24 FE, S23, Z Fold, A-series and
tablets. This is current data, not app scope: any Android device can be added with a
profile and symbol table.

- Methods present: 98260 on 43 profiles, 99491 on 39 profiles.
- Verified methods: 98260 on 11 profiles, 99491 on 7 profiles.
- The app selects a verified method when one exists, otherwise prefers 99491 if present,
  then the first listed method.
- Unverified profiles are still usable but are experiments. A profile that matches one
  firmware may fail on another firmware of the same model.

## What is needed for other devices

1. A profile for the exact kernel release and build: offsets, call sites, symbol table and
   module selection.
2. A real-device run to move the profile from unverified to verified.
3. A check for vendor protections (for example Samsung KDP, RKP, DEFEX) and SELinux
   enforcing state.
4. The installed KernelSU-family manager (KernelSU, OneSU, or a fork) and a shell uid 2000
   process (Shizuku on an unrooted device).

The app can already deploy the bundled reference assets and run either method. Adding a
new device is mostly profile data plus a device test, not a new app.
