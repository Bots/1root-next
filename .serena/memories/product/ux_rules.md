# Safety and UX rules

- Disclaimer gate with scroll-to-accept before any action.
- Profile picker: search, family grouping, separate Tablets group, badges NEW / verified / unverified / methods (`98260`, `99491`); mismatch warning dialog when the selected profile does not match the running kernel.
- Explicit PARKED guidance: do not clean, rerun, or reboot in the same boot; boot_id banner on launch.
- After root: relaunch the KernelSU/OneSU manager; optional auto soft reboot via `ksud soft-reboot` (toggle).
- Log: live, timestamped, levels, copy/share/export; run history persisted.
- Planned UI: AndroidX Compose Material3, dark/light (AMOLED-friendly), i18n en (optional zh/ru/vi from the S26 reference), accessible touch targets.
