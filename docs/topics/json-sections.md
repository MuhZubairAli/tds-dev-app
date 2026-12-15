# json-sections — every section from one JSON file (2026-12-16)

**Summary:** plan `docs/plans/JSON_SECTIONS.md`; tasks and their status `docs/delegated/README.md`. Workers use
`../tds-dev-app-worker` (rules `AGENTS.md`); the architect reviews each `<agent>/NNN-…` branch there (`git fetch` from
the worker clone is not needed: workers push into these local repos), merges into `main`, and asks the user to run
`../tools/push.bat` (pushes from this shell are blocked).

## Open
- Push the new commits (user runs `../tools/push.bat`).
- Next phase (plan): database schema from the JSON file instead of the model classes.
- Ideas: code lists (annex) in the survey file instead of `AllInputsCodes`; a Jump in Migration (No → skip count).

## History
- 2026-12-16: plan approved; decisions in DECISIONS 2026-12-16; worker clone made; TDS skeleton merged into main.
- 2026-12-16: task 002 done (TDS `pk.gov.pbs.tds.survey`, FormBuilder `JsonQuestionChecks`; 27 tests).
- 2026-12-16: task 004 framework done *(T80, preview file)*; gemini started 001 in the worker clone.
- 2026-12-16: task 001 (gemini) reviewed and merged *(T80: JSON Inputs reads the Java-stored entry; G13 and spinners store right)*; 003 open.
- 2026-12-16: task 003 (gemini) merged; dev app reads `survey.json`; T80 check of all 13 sections; fixed 11.27
  (resumed `GroupInputDoubleDualKBI` empty), Inputs code list loaded at app start; noted 11.28.
- 2026-12-16: user: keep the Java sections (both ways); "Open Demo Enumeration Form" asks JSON or Java form
  (stored in preferences `form_version`; TDS hook `_getFormVersions` / `_selectFormVersion`).
