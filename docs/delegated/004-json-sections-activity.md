# 004 — One activity for all sections of `survey.json`

- **Owner:** architect (Claude) · **Branch:** `main` (TDS module, app) · **Depends on:** 002 (001 for its map constructor)

## Pieces (TDS module)
1. `JsonMetaManifest extends MetaManifestBase`: built from `JsonSurvey` (registers each section with the generic
   fragment class of its type, its model and id). The app returns it from `CustomApplicationBase._getMetaManifest()`
   at app start (the database needs the model list before any activity opens), for the file the app names
   (`getSurveyAsset()`, default `"survey.json"`).
2. Generic fragments, one per type: `JsonHouseholdSectionFragment`, `JsonRosterSectionFragment`,
   `JsonMemberSectionFragment`, `JsonIterativeMemberSectionFragment`. Each finds its `JsonSection` by its section
   number and builds: map (`new JsonBasedQuestionnaireMap(section.getQuestions())`), labels (from the map),
   manager (`DefaultQuestionnaireManager` with the model class), eligibility (`EligibilityRule`), `{:name}`
   placeholder, iteration label (`IterationLabel`). Error statements: the app's provider
   (`CustomApplicationBase.getErrorStatementProvider()`, new, default: framework statements).
3. `JsonSectionsActivity extends SectionFragmentsActivity`: intent extras `INTENT_EXTRA_SURVEY_ASSET` (file name)
   and `INTENT_EXTRA_FORM_CONTEXT`. Refuses a file other than the one the app's manifest was built from (clear
   message). `SectionLauncher` opens it when the manifest is a `JsonMetaManifest`.
## App
`CustomApplication` returns `JsonMetaManifest` for `survey.json`; old `MetaManifest`, maps and fragments stay until 005.
## Tests
`JsonMetaManifestTest` (sections, models, fragment class per type); fragment wiring checked on the T80 in 005.

## Status (2026-12-16)
Framework done and checked on the T80 with a local 3-section preview file. Notes for the rest:
- `{:name}` in the **roster** is the answer to its question `name` (`JsonRosterSectionFragment.ROSTER_NAME_VARIABLE`).
- Labels: an empty `LabelProvider` (its `en()` overridden); every label comes from the JSON.
- Left: after 003, the app's `CustomApplication` returns `JsonMetaManifest.fromAsset(this, "survey.json")` (cached in a
  field) and `ErrorStatements.getInstance()` as error provider; `JsonSectionParts.map` uses the new `JsonBasedQuestionnaireMap(JsonQuestion[])` (done after 001).
- Done 2026-12-16: the app switched to `survey.json`. The first T80 run found 11.27 (resumed G13 empty), fixed in FormBuilder 110e72f.
