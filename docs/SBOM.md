# Software bill of materials

Generated from the repository at the current commit. Exact file hashes live in
`assets/manifest.json`; module pins live in `assets/module-hashes.txt`.

## Build toolchain

| Component | Version |
|---|---|
| Gradle | 9.7.1 |
| Android Gradle Plugin | 9.3.2 |
| Kotlin | 2.4.10 |
| Android NDK | r28c (28.2.13676358) |
| JDK | 17 |
| Python | 3.14 |

## Android dependencies

| Component | Version | License |
|---|---|---|
| AndroidX Compose BOM | 2026.09.00 | Apache-2.0 |
| androidx.core:core-ktx | 1.19.0 | Apache-2.0 |
| androidx.activity:activity-compose | 1.13.0 | Apache-2.0 |
| androidx.lifecycle:lifecycle-viewmodel-compose | 2.11.1 | Apache-2.0 |
| androidx.compose.material3:material3 | BOM | Apache-2.0 |
| androidx.compose.ui:ui | BOM | Apache-2.0 |
| androidx.compose.ui:ui-tooling-preview | BOM | Apache-2.0 |
| dev.rikka.shizuku:api | 13.1.5 | Apache-2.0 |
| dev.rikka.shizuku:aidl | 13.1.5 | Apache-2.0 |
| dev.rikka.shizuku:shared | 13.1.5 | Apache-2.0 |
| dev.rikka.shizuku:provider | 13.1.5 | Apache-2.0 |
| Kotlin standard library | 2.4.10 | Apache-2.0 |

## Native payloads

| File | Source | Notes |
|---|---|---|
| assets/libmagicroot.so | native/cve98260.c, ksu_endgame.c, ko_patch.c | 98260 engine + shared endgame |
| assets/magicroot | native/launcher.c, ksu_endgame.c, ko_patch.c | launcher |
| assets/uid0 | native/uid0.c | 6.1 A55 Defex-aware path |
| assets/99491_engine | native/exp99491.c, hold99491.c, endgame99491.c, ksu_endgame.c, ko_patch.c | static 99491 engine |

## KernelSU-family modules (GPL-3.0)

| File | Pin |
|---|---|
| assets/99491_ksu_module.bin | 0a45fdd0e95a3bbf7776a6e404dfd4d736590ed6ef9e3b817696802839215ec2 |
| assets/99491_ksu_module_6.1.bin | 00a4cd9a77cd3ad7089739baf646328f2b3e4e6a750aa72715f5631b2e81a6d2 |
| assets/ksu-ko/*.ko | per-release pins in assets/module-hashes.txt |

## Data assets

| File | Notes |
|---|---|
| assets/profiles.json | profile catalog |
| assets/methods.json | method registry |
| assets/syms/*.ko-syms.txt | deduped symbol tables |
| assets/99491-profiles/* | 99491 profile + syms pairs |
| assets/manifest.json | SHA-256 + size per asset |

See `THIRD_PARTY_NOTICES.md` for source links and license texts.
