# AGENTS.md — TDS (tds-dev-app): rules for every AI agent

Read this file, then `CLAUDE.md` (project rules, layout, build — they apply to every agent), then
`docs/MASTER_CONTEXT.md` (open only the topics your task needs). Workspace map: `../WORKSPACE.md`.

## Roles
| Role | Does | Works in |
|---|---|---|
| User | owner; gives tasks to agents, relays results | — |
| Architect (Claude) | design, task files, reviews, merges into `main`, pushes to GitHub, keeps `docs/` | `tds-dev-app` |
| Worker (Gemini, DeepSeek, …) | does **one** task file from `docs/delegated/` on its own branch | `../tds-dev-app-worker` |

## How a worker does a task
1. In `../tds-dev-app-worker`, in the app repo and in each module repo you will touch: `git checkout main`, then
   `git pull` (your previous task's branches stay as they are; the architect has merged them).
2. Read the task file `docs/delegated/NNN-<title>.md` completely. Do only that task.
3. Create the branch `<agent>/NNN-<title>` (e.g. `gemini/001-json-all-inputs`) in **every repo you change**
   (the app repo and each module repo; a module is its own git repository: `modules/<name>`).
4. Code + tests as the task says. Follow `docs/CODING_STYLE.md`. Java only.
5. Build and test (Windows, in `tds-dev-app-worker`):
   `gradlew.bat :app:assembleTrainingDebug :FormBuilder:testDebugUnitTest :TDS:testDebugUnitTest :app:testTrainingDebugUnitTest`
6. Device checks: **only the emulator** `emulator-5554` (AVD `PBS_Tablet`): `adb -s emulator-5554 ...`.
   How to drive it (dumps, taps in device pixels, typing, reading the database): `../domain/topics/device-operation.md`.
7. Write the result file `docs/delegated/NNN-<title>.result.md` (template in `docs/delegated/README.md`).
8. Commit in each module first, then in the app repo (stage the module pointer). Then push the branches to
   `origin` (the local repos): `git push origin <branch>` in each module, then in the app repo.
9. Report to the user: branch name, commits, test results, anything you could not do.

## Never
- Never commit on `main`, never merge, never force-push, never rebase a pushed branch.
- Never push to GitHub (your `origin` is the local `../tds-dev-app`; leave it so).
- Never work in `../tds-dev-app` (the architect's checkout) or in other projects of the workspace.
- Never use the T80 tablet (serial `221070513`) or the Lenovo tablet; never change device settings.
- Never use the scripts in `../tools` (they belong to the architect's build queue).
- Never drop tables, delete stored answers or change a model without its `@Table(version)` + 1 (see CLAUDE.md rule 4).
- Never loosen or delete a test to make it pass; never put secrets, keys or passwords in code.
- Never edit `docs/` except your result file (the architect keeps `docs/`).
- Never change something outside your task; write what you noticed in the result file instead.
