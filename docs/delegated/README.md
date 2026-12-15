# docs/delegated — task files for other agents

`NNN-<title>.md`: one task, written by the architect (Claude). Owner `worker` = any other agent, `architect` =
Claude's own part (kept here so the plan is in one place). Rules for workers: `../../AGENTS.md`.

| Task | Owner | Status |
|---|---|---|
| [001-json-all-inputs](001-json-all-inputs.md) | worker (gemini) | merged 2026-12-16 |
| [002-json-survey-schema](002-json-survey-schema.md) | architect | done 2026-12-16 |
| [003-survey-json-demo-sections](003-survey-json-demo-sections.md) | worker | open |
| [004-json-sections-activity](004-json-sections-activity.md) | architect | done 2026-12-16 (app reads `survey.json`) |
| [005-device-check-and-cleanup](005-device-check-and-cleanup.md) | architect | device check done; removal cancelled (both ways kept); docs left |

## Result file template (`NNN-<title>.result.md`, written by the worker on its branch)
```
# NNN <title> — result
- Agent / model:
- Branches and last commits: app `<branch>` <sha>; modules/<name> `<branch>` <sha>
- Files changed (every one):
- Build: <command> → result
- Tests: <counts per module, new tests by name>
- Emulator checks: <what was done and seen>
- Not done / problems / things noticed outside the task:
```
