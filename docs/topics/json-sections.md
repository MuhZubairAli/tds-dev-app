# json-sections — every section from one JSON file (2026-12-16)

**Summary:** plan `docs/plans/JSON_SECTIONS.md`; tasks and their status `docs/delegated/README.md`. Workers use
`../tds-dev-app-worker` (rules `AGENTS.md`); the architect reviews each `<agent>/NNN-…` branch there (`git fetch` from
the worker clone is not needed: workers push into these local repos), merges into `main`, and asks the user to run
`../tools/push.bat` (pushes from this shell are blocked).

## Open
- Task 001 (worker) and 002 (architect) first; 003 / 004 next; 005 last.

## History
- 2026-12-16: plan approved; decisions in DECISIONS 2026-12-16; worker clone made; TDS skeleton merged into main.
- 2026-12-16: task 002 done (TDS `pk.gov.pbs.tds.survey`, FormBuilder `JsonQuestionChecks`; 27 tests).
- 2026-12-16: task 004 framework done *(T80, preview file)*; gemini started 001 in the worker clone.
- 2026-12-16: task 001 (gemini) reviewed and merged *(T80: JSON Inputs reads the Java-stored entry; G13 and spinners store right)*; 003 open.
