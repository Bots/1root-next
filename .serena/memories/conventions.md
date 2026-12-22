# Conventions

- User style: no emojis in code or output; use ASCII symbols like `[OK] [!!] * ->`; never use em dashes anywhere (use periods, commas, parentheses). Concise responses matched to the ask.
- PR-only: every change goes through a feature branch and a PR; never push directly to `main`. Branch names `feat/...`, `fix/...`, `docs/...`, `refactor/...`.
- User runs several agent sessions on one repo sometimes: before writing shared files check `git status --short` + file mtimes; if a concurrent writer exists, repair forward adopting its API, never revert.
- Code: pure logic in `:core` (JVM, no Android imports) so it is testable without an emulator; Android/Compose code in `:app`. Tests before implementation.
- Package `dev.bots.rootnext`; keep marketing name in `strings.xml` if a package segment is a Java keyword.
- Serena memory references use the mem: prefix inside backticks; a memory never says when it should itself be read.
