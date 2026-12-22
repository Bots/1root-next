# Git and PRs

- Remote: `origin https://github.com/Bots/1root-next.git` (GitHub account `Bots` is active in `gh`).
- Default branch `main`; PR-only. `gh pr create --base main`, `gh pr merge --squash --delete-branch` when local gates are green.
- No reliable CI gate: the `Bots` GitHub account is billing-locked for Actions (per project wiki). Local build/test script is the gate. Forgejo at `git.botsone.dev` is reachable; its Actions runner is registered for botsmith only, so a new repo has no runner unless one is added.
- After a merge, sync local `main` (`git checkout main && git pull origin main`) before the next branch; verify the previous PR actually merged before branching the next phase.
- Re-read a file before writing if a git operation touched it (staleness guard).
