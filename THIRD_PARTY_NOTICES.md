# Third-Party Notices

Project code is MIT-licensed (see `LICENSE`). Credits to the S26 reference project and bundled components are
listed below. Keep this file and the license texts in `licenses/` when redistributing.

## Reference projects

| Component | Source | License | Notes |
|---|---|---|---|
| S26 reference app (analysis base) | https://github.com/jonrazta89/1Root-S26 | MIT | Fork/derivative base, substantial rewrite planned |
| CVE-2026-98260 PoC/research | https://github.com/woshigenm/CVE-2026-98260 | MIT | Original PoC; `src/` in the S26 reference repo |
| CVE-2026-99491 PoC (S25/S26U) | S26 reference `poc/99491/` (gsmchen / jonrazta89) | MIT | Original 99491 engine |
| OneSU | https://github.com/jonrazta89/OneSU | GPL-3.0 | KernelSU fork used by the manager/module flow |
| KernelSU | https://github.com/tiann/KernelSU | GPL-3.0 | Kernel module and userspace |
| KernelSU-Next | https://github.com/KernelSU-Next/KernelSU-Next | GPL-3.0 | Module compatibility reference |
| Shizuku | https://github.com/RikkaApps/Shizuku | Apache-2.0 | Shell uid 2000 transport (13.1.5) |

## Android dependencies (Apache-2.0)

- AndroidX core-ktx, activity-compose, lifecycle ViewModel/Compose
- AndroidX Compose (Material3, BOM) if used; JetBrains Compose Multiplatform if kept
- Kotlin standard library, kotlinx.coroutines

## Bundled KernelSU modules (GPL-3.0)

When `assets/modules/*.ko` or `ksu-ko/*.ko` binaries are added, record for each file:

- source repo + exact commit (OneSU / KernelSU / KernelSU-Next),
- build instructions (S26 reference `build-lkm.yml`, `poc/99491/patches/onesu-rkp-far-jump.patch`),
- SHA-256 pin in the asset manifest.

Current pinned hashes: 99491 module `0a45fdd0e95a3bbf7776a6e404dfd4d736590ed6ef9e3b817696802839215ec2`
(6.12/6.6) and `00a4cd9a77cd3ad7089739baf646328f2b3e4e6a750aa72715f5631b2e81a6d2` (6.1).
GPL-3.0 requires source availability for the corresponding binary; ship the source links and
build instructions, and keep `licenses/GPL-3.0.txt`.

## Firmware and trademarks

- No proprietary Samsung firmware images or signing keys are redistributed; port tooling
  takes a user-supplied `boot.img`.
- No affiliation with Samsung, Google, KernelSU, or OneSU. Trademarks belong to their owners.
