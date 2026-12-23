# Safety, intended use, and compliance

This repository is a dual-use security research tool: a local root access framework for
Android devices. It is not an attack service, command-and-control server, or malware
distribution point.

## Intended use

- Run locally on a device you own or have explicit permission to test.
- Educational/research/testing use only. No unauthorized access.
- Liability modal before any run: this software may brick your phone, bootloop, panic, or
  lose data. You are responsible for your device and data; by continuing you release all
  liability from the authors and maintainers. Explicit acceptance is required before any
  system change.
- Precautions: exact profile match, manager installed, Shizuku granted, method evidence,
  liability accepted, preflight clear, and no parked zombie. Run is disabled until these
  pass.
- No warranty. Exploits can panic, bootloop, or lose data. Back up first.
- One victim per boot. `PARKED=1` means a launcher holds a zombie: do not clean, rerun, or
  reboot in the same boot. Root is not persistent across reboot.
- Profiles are matched by exact `uname -r` (and model when a release is shared). A wrong
  profile can fail or panic.

## GitHub Terms / Acceptable Use

GitHub's Active Malware or Exploits policy explicitly allows dual-use content and supports
posting content used "for research into vulnerabilities, malware, or exploits", as it has
educational value and provides a net benefit to the security community. Restrictions only
apply in rare widespread-abuse cases (usually content put behind authentication, temporary).
This repo keeps the dual-use/research framing, a disclaimer, and no-warranty language.

- https://docs.github.com/en/site-policy/github-terms/github-terms-of-service
- https://docs.github.com/en/site-policy/acceptable-use-policies/github-acceptable-use-policies
- https://docs.github.com/en/site-policy/acceptable-use-policies/github-active-malware-or-exploits

## Legal and export

- You are responsible for compliance with local laws and regulations.
- Export/trade controls are the user's responsibility. SHA-256 hashing and ELF patching are
  not encryption software.
- No affiliation with Samsung, Google, KernelSU, or OneSU. Trademarks belong to their
  owners (Samsung, Galaxy, One UI, Android, KernelSU, OneSU).

## Intellectual property and licensing

- Project code: MIT (see `LICENSE`), with upstream copyright notices kept.
- Credits to PoC projects: woshigenm (CVE-2026-98260 PoC), gsmchen (CVE-2026-99491 S25 PoC),
  jonrazta89 (OneSU, S26U port, app integration), plus the contributors named in the
  upstream project README.
- KernelSU-family modules (KernelSU, OneSU, or a fork) are GPL-3.0. When binaries are
  bundled, pin the exact source
  commit and SHA-256 in the asset manifest, keep `THIRD_PARTY_NOTICES.md`, and link the
  source + build instructions. See `licenses/GPL-3.0.txt`.
- Shizuku, Compose, AndroidX, Kotlin, kotlinx.coroutines are Apache-2.0. See
  `licenses/Apache-2.0.txt`.
- No proprietary firmware images are redistributed. Port tooling takes a user-supplied
  `boot.img`; derived profile constants and symbol tables are build-specific data.
- No product licensing-key bypass: root is local privilege escalation, not license key
  generation.

## Contact

Open a GitHub issue for bugs or compliance questions. If GitHub restricts the repo, the
maintainer can appeal through GitHub's appeals process.
