# MASTER_CONTEXT — TDS knowledge index

Read this index at the start of a TDS session; then open **only** the topics the task needs. Rules: [master-context](topics/master-context.md).
Plan and status log: `docs/ROADMAP.md`; defects: `docs/FRAMEWORK_AUDIT.md`; decisions: `docs/DECISIONS.md`.
Workspace map and shared domain knowledge: `../WORKSPACE.md`, `../domain/MASTER_CONTEXT.md`.

## Topics
- [master-context](topics/master-context.md) — how knowledge is kept here (index + topics; dates, verified marks, size, check script).
- [log](topics/log.md) — the user's important instructions for TDS, one dated line each.
- [open-work](topics/open-work.md) — what is still to do: uncommitted fixes 11.1–11.5, findings 10.x / 11.x, roadmap phases.
- [build-and-tools](topics/build-and-tools.md) — building through watch.bat, devices, git in submodules, line endings.
- [modules](topics/modules.md) — the six modules, dependency direction, where things live.
- [json-sections](topics/json-sections.md) — **in progress:** all sections from `survey.json`, one activity; tasks 001–005, worker clone.
- [dus-app](topics/dus-app.md) — the Drug Use Survey app built on TDS (`../drug-use-survey`): status, test campaign.

## Specifications (long documents; open only the section you need)
- `docs/FRAMEWORK_AUDIT.md` — every known defect by §; section 10 = DUS test campaign, 11 = Inputs test section.
- `docs/ROADMAP.md` — phases 0–6 and the status log. `docs/DECISIONS.md` — decisions. `docs/CODING_STYLE.md` — style.
- `docs/JSON_FORM_FORMAT.md` — TDS's JSON form format (`JsonBasedQuestionnaireMap`). `docs/SECTION_FRAGMENTS_GUIDE.md`.
- `docs/plans/` — `ANSWER_TREE.md`, `RADIO_CHECKED_PER_OPTION.md` (2026-12-01 FormBuilder work).
