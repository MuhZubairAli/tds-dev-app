# 003 — `survey.json`: the 13 demo sections in one file

- **Owner:** worker · **Branch:** `<agent>/003-survey-json` in the app repo
- **Plan:** `docs/plans/JSON_SECTIONS.md` (file format) · **Formats:** `docs/JSON_FORM_FORMAT.md` · **Rules:** `AGENTS.md`
- **Depends on:** 001 (all input types in JSON) and 002 (`JsonSurvey`) merged into `main` — `git pull` first.

## Goal
Write `app/src/main/assets/survey.json` holding every section of the dev app, in the order of
`app/.../MetaManifest.java` `registerSections()`: Inputs, Roster, Housing, Health, Trips, Assets, Agriculture,
Income, Energy, Water & Sanitation, Food Security, Migration, Remarks (`id` = the identifier given there).
Nothing else in the app changes in this task (the activity that uses the file is task 004).

## Sources per section
| Section | type | model | questions from | labels from |
|---|---|---|---|---|
| Inputs | household | `pk.gov.pbs.tds_dev.inputs.AllInputs` | `assets/inputs.json` (task 001) | — |
| Roster | roster | `…models.HouseholdRoster` | `maps/RosterMap.java` | `assets/roster` |
| Housing | household | `…models.HousingCondition` | `maps/HousingConditionMap.java` | `assets/housing` |
| Health | member | `…models.MemberHealth` | `maps/MemberHealthMap.java` | `assets/health` |
| Trips | iterativeMember | `…models.MemberTrip` | `assets/trips.json` | — ; `iterationLabel` `"Trip {ino}: {destination}"` |
| Assets … Remarks | household | `…extra.<Model>` (see MetaManifest) | `extra/<Name>Map.java` | `assets/<name>` (see each fragment's `constructLabelProvider`) |

The fragment classes tell the section type (`extends HouseholdSectionFragment` → household, `RosterSectionFragment`
→ roster, `MemberSectionFragment` → member, `IterativeMemberSectionFragment` → iterativeMember; `ExtraHouseholdFragment`
is household). No section has an eligibility rule today: leave `eligibility` out.

## Translating the Java maps
- Statements, hints and option labels come from the label files (`<index>=…`, hint lines `_<index>=…`,
  options `<index>_<code>`, check boxes `<index><code>`). Keep the texts exactly; keep `{:name}` placeholders.
- Validators: `required()` → `"required"`; `NaturalNumberValidator(a, b)` → `"natural:a:b"`; no validator →
  leave out. Input types: `InputType.TYPE_CLASS_NUMBER` → `"TYPE_CLASS_NUMBER"`, etc. `ColumnCount` as given.
- **Skip rules** (`setConditions(MapConditions.askOnlyIfYes("x"))`, decision 2 = Jumps only): put a `Jumps`
  parameter on question `x`: the "No" code jumps past the skipped question — to the question after it, or `END`
  if it was the last (`"2:END"`). Check the yes/no codes in the label file. List every such conversion in your result.
- Use the existing variable names (the model fields); do not rename anything.

## Test (app `src/test`, plain JUnit): `SurveyJsonTest`
1. Read `src/main/assets/survey.json` (path relative to the app module) and call `JsonSurvey.problems(json)`:
   the list must be empty (this checks every question and every stored field against the models).
2. The section ids, in order, equal `MetaManifest`'s identifiers, and each section's model equals the model
   registered there (`MetaManifest.getInstance()` may need Android — if so, compare with a list in the test).

## Done when
- `SurveyJsonTest` and all other unit tests pass; the app builds.
- Result file lists: each section done, each skip rule converted, anything that could not be expressed in JSON
  (with the Java line it comes from).
- Branch pushed to `origin`.
