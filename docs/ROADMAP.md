# TDS Framework — Roadmap

**Goal:** turn the TDS modules into a stable, modern, easy-to-use base for the ERP survey/census data-collection app (forms defined on the ERP portal, delivered as JSON, rendered and validated on device, auto-synced).

**Backlog source:** `docs/FRAMEWORK_AUDIT.md` (106 findings: 12 S1, 21 S2, 26 S3, 47 S4). Refer to findings by section number (e.g. "§3.6").

## Guiding principles

1. **Stabilize before redesigning.** No large refactor of code that has no tests.
2. **Bottom-up, one module at a time:** Utils → DatabaseSchemaGenerator → Database → FormBuilder → GeoMap → TDS.
3. **One fix = one test = one commit.** Commit message references the audit § number.
4. **Never break collected data.** Any DB change must keep existing on-device data readable (migrations, not drops).
5. Record every significant decision in `docs/DECISIONS.md`.

## Phase 0 — Foundation

**Set aside by the user (2026-12-15):** not worked on for now. Mapbox is not used by TDS and was removed (§5.4).

- [ ] **Rotate leaked secrets** — hardcoded shared secret (§5.2) (Mapbox token: removed with Mapbox, §5.4). Repos are public; move secrets to `local.properties` / CI secrets, never commit them.
- [ ] First commit in the root repo `tds-dev-app` (currently has no commits); working branch (e.g. `dev`) in each submodule.
- [ ] Unify build config: one version catalog (`gradle/libs.versions.toml`) used by all modules; same `compileSdk`, `targetSdk`, Java version everywhere (currently modules mix compileSdk 35 / targetSdk 33 / Java 8 with app targetSdk 37 / Java 11). Migrate module `build.gradle` (Groovy) → `.kts` (optional but consistent). Fix the Gradle 10 incompatibility.
- [ ] CI: GitHub Actions running `assembleDebug`, `lintDebug`, unit tests on every push/PR.
- [ ] Record the lint baseline (numbers in audit §1) to track progress.
- [ ] Create `docs/DECISIONS.md`; keep `CLAUDE.md` current.

## Phase 1 — Safety net (tests)

- [ ] Test infrastructure in every module: JUnit 4, Robolectric for Android-dependent code.
- [ ] Characterization tests (capture current behavior before changing it):
  - Database: insert/read round trip for every supported type incl. NULL, boolean, boxed types (§3.6, §3.7).
  - ValueStore: numeric formatting/parsing under non-English locales (§3.8); shared constants (§3.9).
  - Validator: simple, conditional, compound AND/OR rules (§3.10, §3.11).
  - Form JSON parsing using **real sample JSON from the ERP portal** (store in `src/test/resources`).
- [ ] Coverage report (JaCoCo) per module.

## Phase 2 — Fix S1 / S2 bugs

Order matters — root causes first (audit §2):

- [x] §2.1 `Constants.DEBUG_MODE` hardcoded `true` → `TdsConfig`: training mode by product flavor, diagnostics by `BuildConfig.DEBUG` (2026-11-11, needs build + device test).
- [x] §2.2 `ExceptionReporter.handle()` inverted → always logs to an app-private file; rethrows only in debug builds (2026-11-11, needs build + device test).
- [x] §2.3 Global crash handler with `System.exit(0)` → one `CrashHandler`: log, best-effort save, delegate (2026-11-11, needs build + device test). Autosave after each answer: done 2026-12-15 (§11.6).
- [x] §3.1 Dummy session created automatically → `getLoginPayload()` only reads; training builds sign in with the "Training Mode" button (2026-11-11, checked on emulator).
- [x] §3.2 "Training Mode" login: hidden by default, shown only in the training flavor; `loginForTraining()` private and refuses production builds (2026-11-11, production build not run on a device).
- [x] §3.3 Backup restore checks: independent owner + integrity checks, all rows checked before writing, missing config keeps checks on, integrity value fixed (2026-11-11, restore not run on a device).
- [x] §3.4 `getAllData` returned no rows (`WHERE null`) → blank criteria means no criteria; blank criteria on `delete` is rejected (2026-11-11, backup not run on a device).
- [x] §3.6 NULL read as 0/false, §3.7 booleans and byte arrays not stored correctly → fixed in `DatabaseUtils` (2026-11-11).
- [x] §3.8 `ValueStore` locale-dependent numbers, §3.9 mutable shared constants → fixed (2026-11-11).
- [x] §3.12, §4.1 Database upgrades keep the data: fixed file names, old `_vN` files adopted, additive `onUpgrade` / `onDowngrade`; version stays the sum of table versions, per-model versions recorded in `_model_versions` (2026-11-12).
- [x] §3.13 A save that does not leave the section no longer makes the next save insert again (duplicate roster member, "save failed" on tabs); section fragments only
- [x] Validation bypass §3.10, §3.11 (§3.11: 2026-11-12; §3.10: 2026-12-15, tests `ValidatorConjunctTest`).
- [x] §3.5 Zip Slip → `ZipExtractor`: rejects entries outside the folder, too many entries, too much data; backup archives are signed (`BackupSignature`) (2026-11-11). Public storage and the exported receiver are still open.
- [ ] Security §3.5 (rest of the chain), §4.5, §4.6, §4.9, §4.13–§4.17.
- [ ] Sync/upload §4.4, §4.10–§4.12.
- [ ] Remaining S2 items, then S3 by priority.

## Phase 3 — Support current Android devices

- [ ] Target the latest stable SDK across all modules; decide final `minSdk` (record in DECISIONS).
- [ ] Foreground service types (§4.2); receiver export flags (§4.3); exported components (§4.5).
- [ ] Scoped storage; no PII on public storage (§4.15, §5.13).
- [ ] Replace JobScheduler sync with **WorkManager** (retries, constraints, backoff).
- [ ] Runtime permission flows (location incl. background, notifications, camera); trim library-declared permissions (§5.6).
- [ ] Edge-to-edge (enforced from Android 15), predictive back, dark theme sanity.
- [ ] R8 shrinking + keep rules for release builds (§5.5); network security config (§5.1).
- [ ] Test matrix: oldest supported API, a mid API, latest API; at least one low-end real device used in the field.

## Phase 4 — Design cleanup

- [ ] **Decision: Room vs custom ORM.** Evaluate Room as a replacement for Database + DatabaseSchemaGenerator. If keeping the custom ORM:
  - Turn DatabaseSchemaGenerator into an **annotation processor** that reads models at compile time (source order preserved) and generates the schema JSON or mapper code — no runtime reflection.
  - Cursors in `try-with-resources` (§5.11), parameterized SQL only.
- [ ] Remove static mutable global state (§3.9, §5.10); fix leaks (§5.8, §5.9).
- [x] **Builder** for questionnaire maps: fluent `QuestionBuilder` / `GroupInputBuilder` in `QuestionnaireBuilder` (`kbi`, `rbi`, `cbi`, `gi`, `giRBI`, ...) for the question types LFS and HBS use; `KeyboardInput.builder`, `GroupInputSPI.builder` (2026-11-12). Still to do: the remaining `prepareGI_...` families and the other input classes with many constructors.
- [ ] Patterns where they help:
  - **Factory / registry**: JSON question type → input component.
  - **Strategy**: validation rules, composable (AND/OR/NOT).
  - **Repository + ViewModel (MVVM)**: data access and screen state.
  - **Builder**: framework configuration for consuming apps (`TDS.init(config)`).
  - Dependency injection (Hilt or simple manual DI).
- [ ] Define the public API of each module; use `api` vs `implementation` correctly so apps only see what they should.
- [ ] Delete dead / duplicate code once covered by tests.

## Phase 5 — JSON form engine

- [ ] Agree a **versioned JSON form contract** with the ERP portal team (form, sections, question types, options, validation rules, skip/display logic, repeat groups, calculated fields). Write it as a JSON Schema in `docs/`.
- [x] Parser + validator for incoming form JSON (reject/flag unsupported versions). `JsonBasedQuestionnaireMap` (all input types, 2026-12-16) rejects what it cannot build; the survey file (`JsonSurvey`) checks `formatVersion`, types, models and fields and lists every problem (2026-12-16).
- [x] Renderer: sections → screens/fragments: `JsonMetaManifest` + generic section fragments + `JsonSectionsActivity`; the dev app runs all 13 demo sections from `survey.json` (2026-12-16, T80). Java sections stay usable next to it.
- [ ] Rule engine for validation and skip logic. Deliberately postponed: the rule language and its terms are decided once the app is stable (DECISIONS 2026-11-12); until then simple validators and simple jumps only.
- [ ] Storage of responses (support form versions changing over time).
- [ ] Auto-sync: queued, retryable, idempotent uploads; conflict handling.

## Phase 6 — Documentation & sample app

- [ ] README per module: purpose, public API, example usage.
- [ ] `app` module as a working reference app using a sample form JSON.
- [ ] "How to build a new survey app on TDS" guide.

## Status log

| Date | Phase | Done |
|---|---|---|
| 2026-11-03 | — | Roadmap created |
| 2026-11-04 | (side task) | Fragment-hosted sections: `ISectionContext` (FormBuilder), `pk.gov.pbs.tds.section_fragments` (TDS), demo in app. See DECISIONS.md |
| 2026-11-12 | (UI) | Section tabs (`activity_section_fragments.xml`, TDS): selected tab has the accent colour as background instead of an accent line; tab bar uses the header colour (`colorGray4`). Checked on the emulator in both themes |
| 2026-11-12 | (UI) | Demo app: 8 small household sections added (package `pk.gov.pbs.tds_dev.extra`, 12 sections in total) to test the UI with many sections. Found: after Enter on a keyboard question, focus moves to a tab and the tab row scrolls away from the selected tab (open) |
| 2026-11-12 | (UI) | Resumed household sections move to the last restored question and hide the top container, like member sections (`SectionFragment.resumeSection()`, TDS). See DECISIONS.md. Checked on the emulator: new, half-answered and complete entries, short and long sections. Not checked: form opened directly on a stored section (the demo button always opens section 0), read-only mode |
| 2026-11-12 | (UI) | Top container of fragment sections: equal space on all four sides. The toolbar's own side padding (8dp on tablets only) is removed in the four `fragment_section_*.xml` layouts (TDS). Checked on the emulator for household, roster, member and iterative sections |
| 2026-11-12 | (new app) | `drug-use-survey` project created (uses the modules of `tds-dev-app`); builds, installs and reaches the main menu in training mode on the emulator. No sections yet. Today's work in `tds-dev-app` committed (FormBuilder, TDS, app) |
| 2026-11-12 | (Drug Use Survey) | Section 1 (household roster) built from the questionnaire PDF: model, labels, map, fragment, column 1.9 calculated. Checked on the emulator: four members added, one edited, numbers recalculated. Outline: `drug-use-survey/docs/FORM_OUTLINE.md` |
| 2026-11-12 | (Drug Use Survey) | Section 2 (general information, each eligible member) built and checked on the emulator: working, not working and contributing family worker paths, "specify" text, eligible members only. Training builds never sync (`SyncScheduler`, TDS) |
| 2026-11-12 | (Drug Use Survey) | Section 3 (health) built and checked on the emulator: skips, "specify" texts, conditions and medicines chosen from the code lists by code and by description. Section 2 sub-columns renamed to letters |
| 2026-11-12 | (Drug Use Survey) | Section 4 (medicines without advice) built as one group question with a check input per substance; checked on the emulator: full row, (4.3) No, (4.4) never, nothing ticked for the other substances |
| 2026-11-12 | (Drug Use Survey) | Section 5 (tobacco products) built as a check-input grid and checked on the emulator: product in use with number, "any other" with its name and (5.1) never, products not ticked |
| 2026-11-12 | (Drug Use Survey) | Section 5: the name of "any other" product is an autocomplete input. Found in the framework: a group input whose model field is missing loses its other answers silently (`QuestionnaireManager.fillModel` swallows the exception) (open) |
| 2026-11-12 | (Drug Use Survey) | Section 6 (awareness of 20 substances) built as a check-input grid and checked on the emulator: "other (specify)" source, "any others" with its name, substances not ticked |
| 2026-11-12 | (Drug Use Survey) | Section 7 (substances used by people the respondent knows) built as a check-input grid and checked on the emulator: one substance with all of 7.1-7.7, the rest not ticked |
| 2026-11-12 | (Drug Use Survey) | Section 8 (substances used by the member) built as a check-input grid and checked on the emulator: full row, (8.3) No, substances not ticked |
| 2026-11-12 | (Drug Use Survey) | Section 9 (drug dependence) built: one primary substance, 9.1-9.19 with the printed skips, only for members with a Yes in (4.3) or (8.3). Checked on the emulator for two members (stored values, skips, member list). Found in the framework: (a) after a first save that does not leave the section (e.g. "Go to next section" in the last section) the next save inserts again, fails on the unique key and blocks the tabs until Exit; (b) `ViewModelSection.getSectionEntriesFor(model, formContext)` also filters by the current member although its Javadoc says household; (c) a `MemberModel` cannot be created in a unit test because its constructor reads the login from the application. None of the three is fixed yet |
| 2026-11-12 | (Drug Use Survey) | Section 10 (treatment for drug problems) built for the same members as Section 9; (10.1) is a critical question. Checked on the emulator: treated with "other" place, not treated, stored values, and changing (10.1) of a saved entry. Found: a question that controls a skip must be critical, otherwise a changed answer leaves the answers of the now skipped questions in the stored row |
| 2026-11-12 | (Drug Use Survey) | The 17 questions that control a skip in Sections 2, 3 and 9 are now critical as well. Checked on the emulator: (9.18) Yes to No removes the stored (9.19); (9.3) No to Yes asks (9.4) and keeps the later answers; (3.2.1) refuses a tap on the lock and restarts on a long press. Section 2 not checked on the emulator |
| 2026-11-12 | (framework, found, not fixed) | Save defect confirmed in a second place: a section fragment decides insert or update from the view model's resume model, which is not set after an insert and is cleared after an update. When a save succeeds but the fragment stays (no next/previous section), the next save inserts again. Member/household sections: the unique key rejects it and the tabs are blocked until Exit. Roster: "Previous Section" pressed twice stored the same member twice (sno 5 and 6; test rows set to status 0). Fix options are with the user |
| 2026-11-12 | §3.13 (new) | Fixed: a save keeps the stored entry as resume model; `forgetCurrentEntry()` clears it only when the form is cleared for a new entry. Checked on the emulator in both apps (roster, last section, member section, household section, trips). `ActivitySection*` left as is (decision) |
| 2026-11-12 | (Drug Use Survey) | Section 11 (reason behind drug use, adult depression) built for every eligible member; (11.1) is a check box question asked only of members who ever used a substance. Checked on the emulator for three members (two users, one non-user) and the stored values. Fixed in the app: a deleted member with a number in (1.9) still counted as eligible. Found in the framework: `MemberSectionFragment.filterHouseholdMembers()` does not leave out deleted members (the roster does) |
| 2026-11-13 | (Drug Use Survey) | Section 12 (harms from others' drug use, interviewer's comments, end time) built for every eligible member; all 12 sections of the form are now built. Checked on the emulator: one member, stored values, hours and minutes out of range refused. Found in the framework: when no input has focus (e.g. after a validation message), the Enter key lands on a section tab and opens that section; this explains the earlier "wrong section opened" cases |
| 2026-11-13 | (Drug Use Survey) | Checks between questions C1-C10 and text validators added; (4.8) shown for all five medicines; rules in `pk.gov.pbs.dus.rules` with unit tests (39 tests in the app). Each check was triggered and corrected on the emulator |
| 2026-11-13 | (Drug Use Survey) | Test campaign on the emulator (performance, stability, security): `drug-use-survey/docs/TEST_REPORT.md`. No crash in the forms; framework findings F1-F7 added to the audit (section 10): open entry lost when the app is killed in the background, "Start Listing" crashes (no `BlockBoundary` table), next section does not keep the member, Enter key opens a tab, and three smaller ones. None fixed yet |
| 2026-12-01 | (test) | Demo app: section "Inputs" (`pk.gov.pbs.tds_dev.inputs`, labels `assets/inputs`) with one question for every input of FormBuilder (11 singular, 24 group questions); answered on the emulator and the stored row checked. Five crashes/hangs in FormBuilder fixed in the working copy, not committed (audit 11.1-11.5); 17 more findings recorded as audit section 11 (open) |
| 2026-12-01 | (FormBuilder) | RadioChecked with sub-inputs per option (`RadioCheckedBranch`, builder `option(...)`, fixed answers layout) and a first read-only answers tree (`answers.Answer` / `Answers`). 73 FormBuilder unit tests pass (24 new for RadioChecked, 6 for Answers); TDS and Drug Use Survey build and pass their tests. Checked on the emulator (demo G18): options 1, 2/3 and 4, switching back keeps typed values, required sub-input refused, stored row (code 1, 3, 1, other branch NULL). Restore of a stored entry checked only by unit test. Not committed |
| 2026-12-01 | (FormBuilder) | Fixed: a resumed entry whose first required unanswered question follows a header stopped at the header (nothing asked). `ResumeRule` leaves trailing headers out of the restored part, so they are asked again and the form moves on. 3 new `ResumeRuleTest` tests; checked on the emulator (Inputs section resumes to S1). Not committed |
| 2026-12-15 | §5.4 | Mapbox removed from GeoMap (TDS does not use it): commented-out token lines removed from the manifest, Mapbox tile source out of `CustomMapUtils` (no offline files → osmdroid default online tiles). Phase 0 set aside by the user |
| 2026-12-15 | (workspace) | Workspace reorganised: TDS docs moved from the workspace root into `tds-dev-app/docs`; own `CLAUDE.md`, `AGENTS.md`, `docs/MASTER_CONTEXT.md` + `docs/topics/`, `scripts/check_context.py`. Workspace map `../WORKSPACE.md`; old `assets/` now `../domain/reference/` |
| 2026-12-15 | §10.1 | Open entry stored when the app goes to the background (`SectionFragment.onStop`, TDS 8a8485b of 2026-12-01). Checked on the T80 with the dev app (Inputs section): 2 answers, Home, force-stop, reopen → restored; a third answer, again → restored, still one row in `AllInputs` (inserted, then updated). Not checked: a question unlocked for a change (save skipped by design), the DUS app |
| 2026-12-15 | §10.3 | Closed as by design (user): enumerators work section by section; see DECISIONS.md |
| 2026-12-15 | §10.2 | `BlockBoundary` added to the framework models (`MetaManifestBase`); test `getModels_includesBlockBoundary`. Dev app and Drug Use Survey build; on the T80 the existing database was upgraded and "Start Listing" opens the map |
| 2026-12-15 | §10.6 | Member sections leave out deleted members (`MemberFilter`, test `MemberFilterTest`; roster and member spinner use the same test) |
| 2026-12-15 | §10.5 | `GroupInputChecked.getAnswers()` leaves the slots of a sub-input without answers empty (test `GroupInputCheckedTest`) |
| 2026-12-15 | §10.4 | Section tabs and the questions' reset / lock buttons take no key focus. On the T80: Enter three times with no input focused stays in the section, focus on a question's next button (on a locked question it scrolls to the next unlocked question and flashes it), answers unchanged |
| 2026-12-15 | §11.6 | Open entry stored after every confirmed answer; crash save stores confirmed answers only. Tests `AnswerSaveSchedulerTest`. On the T80: S4 answered, app force-stopped while on screen (no onStop, no crash handler), restarted: S4 in the database and restored |
| 2026-12-15 | (members) | Sections other than the roster list only members whose roster entry is completed and who are not deleted (`MemberRules`, `MemberFilter`; tests `MemberFilterTest`). On the T80: a member with two roster answers is resumed in the roster and not offered by a member spinner in Inputs. Drug Use Survey builds and its unit tests pass; not run on a device |
| 2026-12-15 | §4.7 | LocationService always gets its mode; Splash and Login start PASSIVE (user: saves battery). T80: passive request after launch, gps after "Start Listing" |
| 2026-12-15 | §4.8 | (0, 0) = "location not found" (user): marker named (`ILocationChangeCallback.notFound()`, `onLocationUnavailable()`), output unchanged; DECISIONS. Build only (login timeout not reachable in training mode) |
| 2026-12-15 | §3.10 | AND / OR parts of validators are checked; `OptionalValidator` checks its rule with its parts; error messages name the failed part. 7 tests. Unused by every form so far, so no stored data was affected |
| 2026-12-15 | (JSON) | `RadioChecked` sub-questions per option in JSON: `ShownWhen` (5 tests `JsonRadioCheckedBranchesTest`); dev app Trips gets "Where did … stay?" (`MemberTrip` version 3: `stay`, `stay_cost`, `stay_relation`). On the T80: Hotel shows the cost, "With relatives" the relation, "Other" nothing; empty required follow-up refused; switching keeps the hidden value (not stored); stored row 1/2500/NULL, after the change 2/NULL/"Uncle"; existing trip kept with empty new columns (upgrade to version 3); restored after force-stop and restart |
| 2026-12-15 | §11.7 | A resumed singular `AutoCompleteKeyboardInput` shows its answer and the resume goes past it (4 tests `AckbiResumeTest`). T80: S7 "Lahore" restored after force-stop and restart, form asks S8. Drug Use Survey builds and passes its tests |
| 2026-12-16 | (JSON) | Plan: all sections from one `survey.json`, one activity (`docs/plans/JSON_SECTIONS.md`); tasks 001–005 in `docs/delegated/` (001, 003 for a worker agent in `../tds-dev-app-worker`). TDS-Main `skeleton` merged into `main` |
| 2026-12-16 | (JSON) | Tasks 001–004 merged; dev app reads `survey.json`; T80 check of all 13 sections done (005); fixes 11.27 (resumed G13 empty), Inputs code list loaded at start; noted 11.28. Java sections kept (both ways); "Open Demo Enumeration Form" asks JSON or Java form |
| 2026-12-16 | (test) | Every question of the demo section Inputs answered on the T80 (G19–G22 by the user): entry stored once, completed; restart restores the answers. New findings 11.24, 11.25; seen again 11.8, 11.9, 11.14, 11.15, 11.16, 11.18 |
| 2026-12-16 | (JSON) | Task 001 merged (worker gemini): every input that holds or shows data can be written in JSON (13 new types, `ButtonValues`, `Titles`, `SubLabels`, `Values`, `RatingLabel`, `Value`); audit 11.8 and 11.15 fixed; the demo Inputs section is built from `assets/inputs.json`. T80: the JSON section reads the entry stored by the Java map; spinners store codes from 1 |
