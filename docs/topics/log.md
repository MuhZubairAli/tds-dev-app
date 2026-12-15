# log — the user's important instructions (TDS)

- 2026-12-15: Mapbox is not used by TDS — remove it; Phase 0 set aside [open-work]
- 2026-12-15: workspace reorganised: TDS docs into `tds-dev-app/docs`, own MASTER_CONTEXT; workspace map in `../WORKSPACE.md` [master-context]
- 2026-12-15: enumerators collect data section by section; the next section opening the first unfinished member is fine (10.3 by design) [open-work]
- 2026-12-15: outside the roster, a member appears only if the roster entry is completed and not deleted [modules]
- 2026-12-15: crash save keeps confirmed answers only (option A); save after every confirmed answer approved [open-work]
- 2026-12-15: status 11 = entry needs re-sync; a row is synced when `sid` (server insert id) is not null [modules]
- 2026-12-15: location service passive at launch, active only when a screen needs it [open-work]
- 2026-12-15: location (0,0) means "location not found"; consumers rely on it (no null, no other JSON) [open-work]
- 2026-12-15: JSON RadioChecked per option: `ShownWhen` on sub-questions (option A) [open-work]
- 2026-12-16: one JSON file for all sections + one activity; worker agents in `../tds-dev-app-worker`; skeleton merged into main [json-sections]
