# open-work — what is still to do in TDS (2026-12-15)

**Summary:** from `docs/ROADMAP.md` and `docs/FRAMEWORK_AUDIT.md` §10–11. Verified against the files on 2026-12-15.

## First
- **Uncommitted fixes 11.1–11.5** (Inputs test section, 2026-12-01, earlier Claude session): FormBuilder working tree has
  changes in GroupInputBuilder, ResumeRule, Askable, GroupInputCBI / KBI2x / RBI / Selectable / Checked / RadioChecked and
  `FluentBuilderUsageTest`; app: `MetaManifest.java`, `MemberHealthFragment.java`, `strings.xml`, assets. Review, test,
  commit one fix per commit (audit § in the message), then update the pointers.
- Uncommitted deletion of the old `tools/` scripts in the repo (moved out on 2026-11-12) — commit it.

## Findings not fixed (audit §10, DUS test campaign)
10.1 S1 open entry lost when the app is killed in the background · 10.2 S2 "Start Listing" crashes (`BlockBoundary` table
missing) · 10.3 S2 next section does not keep the member · 10.4 S3 Enter selects a section tab · 10.5 S3
`GroupInputChecked.getAnswers` NPE · 10.6 S3 deleted members kept by `filterHouseholdMembers` · 10.7 S3 changed answer does
not re-check later questions (design) · 10.8 S4 specify dialog accepts anything · 10.9 S4 small API issues.

## Findings not fixed (audit §11, Inputs test section)
11.6 S1 crash save not reliable · 11.7–11.12 S2 (AutoComplete resume, DoubleDualKBI validators, spinner placeholder accepted,
`SGExpenditureKBI4x` reverses digits, Checked with code label stores nothing, debug/release label difference) ·
**11.22 S2 login screen ships a literal password in every build** · 11.13–11.18 S3 · 11.19–11.21, 11.23 S4.

## Roadmap
Phase 0 set aside (user, 2026-12-15); Mapbox removed (§5.4). Phases 1–6 open (tests, S1/S2 bugs, current Android,
design cleanup, JSON form engine, docs) — `docs/ROADMAP.md`.

## History
- 2026-12-15: created from the roadmap and the audit.
