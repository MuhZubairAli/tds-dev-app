# Decisions

One entry per significant decision: what was decided, why, and what it affects. Newest first.

---

## 2026-12-16 — All sections of a survey from one JSON file; work shared with other agents

**Decision (user).** `app/src/main/assets/survey.json` describes every section (type, id, model, eligibility,
iteration label, questions); one activity (`JsonSectionsActivity`) shows them; existing models for now, schema
from JSON in the next phase. Skip logic: `Jumps` only. Eligibility: `ageMin`, `ageMax`, `gender`, `relation`.
Buttons that write a value can be described; action buttons stay Java. Other agents work in
`../tds-dev-app-worker` on `<agent>/NNN-…` branches (remotes = the local repos); Claude reviews, merges into
`main` and pushes. TDS-Main's `skeleton` was merged into `main`, the branch all repos use from now on.
Plan: `docs/plans/JSON_SECTIONS.md`; tasks `docs/delegated/`.

---

## 2026-12-15 — JSON RadioChecked: each option its own sub-questions (`ShownWhen`)

**Decision (user).** In JSON, a sub-question of a `RadioChecked` names the option codes it is shown
for: `"ShownWhen": "2,3"`. Sub-questions with the same codes form the follow-up of those options
(`option(...)` of the builder); an option no sub-question names shows nothing. All sub-questions
or none have it; it cannot be combined with `CheckedWhen` (the older one-set form, still valid).
Chosen over options carrying their own `subQuestions`: smaller change, existing forms stay valid.

**Affects.** `docs/JSON_FORM_FORMAT.md`. The ERP portal team must be told (it generates the JSON);
this is TDS's proposal for the versioned form contract (ROADMAP Phase 5). Checked on the T80: the columns of an
option that is not chosen are stored NULL, also after a change (the update writes every column of a fresh model).

---

## 2026-12-15 — Location (0, 0) means "location not found"

**Decision (user).** A location that could not be found is stored and sent as latitude 0,
longitude 0 (provider `"mockLocation"`), never as null, so every consumer gets the usual JSON.
The marker is built by `ILocationChangeCallback.notFound()` (Utils); a timeout of
`verifyCurrentLocation` calls `onLocationUnavailable()`, which passes the marker by default.
Code that calculates with a location (inside the block, distance, map centre) checks
`LocationUtils.isValidLocation()` (GeoMap: not null and not (0, 0)) first.

**Affects.** Audit §4.8 is by design, now explicit. Output unchanged. Login keeps falling back
silently after 30 s.

---

## 2026-12-15 — Every confirmed answer is stored; crash save stores confirmed answers only; members outside the roster

**Decision (user, plan approved).**
1. The open entry is stored shortly after each confirmed answer (question locked by "next" or the
   lock button): `ISectionContext.onAnswerConfirmed()` (FormBuilder) → `SectionFragment` saves via
   `AnswerSaveScheduler` (300 ms, a burst of confirmations is one write). Same rules as the
   background save (10.1): confirmed answers only, nothing while an earlier question is unlocked.
2. The crash save (fragments and `ActivitySection`) stores confirmed answers only; it no longer
   marks unlocked questions as locked. A crash loses at most the question being answered.
3. Members: the roster lists every member who is not deleted; every other section (member lists,
   member spinner, `HouseholdMembersSpinnerInput`) lists only members whose roster entry is
   completed and who are not deleted (`MemberRules`). "Not deleted" is `status != 0`: a member
   changed after it was synced (status 11, must be synced again) stays listed (before, `status == 1` dropped such members).

**Why.** Audit §11.6: the crash save failed after a second crash and never runs on an ANR.

**Affects.** `onSectionModelStored` now runs after every answer (Drug Use Survey Sections 4 and 8
re-sync dependent entries each time). Partial entries (status "opened") are stored from the first
answer. The legacy activities (`MemberActivity`, `RosterActivity`, …) keep their own member lists.

---

## 2026-12-15 — Member sections: the next section opens the first unfinished member (10.3 by design)

**Decision (user).** "Go to next section" keeps opening the first eligible member without a completed
entry, not the member just interviewed. Enumerators collect data section by section (all members
through one section, then the next), the member spinner shows whose entry is open, and the
enumerator may choose any member there.

**Affects.** Audit 10.3 is closed as by design; `navigateToSection` and
`MemberSectionFragment.determineCourseOfAction` stay as they are. If a survey is ever interviewed
member by member, revisit this (keep the current member, or a per-survey setting).

---

## 2026-12-01 — RadioChecked: sub-inputs per option, fixed answers layout

**Decision.** `GroupInputRadioChecked` holds its sub-inputs in branches (`RadioCheckedBranch`):
each branch belongs to one or more option codes; an option without a branch shows nothing.
Choosing an option shows its branch and hides the others; only the shown branch is validated,
reported (`getAnswers()`) and stored (`exportAnswer`), and `importAnswer` restores only the branch
of the stored code.

- **Answers array:** `[code | specified text (if an option is specifiable) | branch 1 inputs |
  branch 2 inputs | ...]`, each sub-input `getAnswersLength()` positions, in declaration order; the
  layout does not change with the chosen option, positions of other branches are null.
  `getAnswerPosition(index)` gives a sub-input's position.
- **Builder:** `giRadioChecked("q").option(1, inputs...).option(new int[]{2, 3}, inputs...)`.
  The older `add(...)` + `checkedWhen(...)` (one set of sub-inputs) still works as one branch and
  cannot be mixed with `option(...)`.
- The constructor refuses a code that is not an option, a code in two branches and a sub-input
  index used twice.
- Switching option keeps what was typed in the hidden branch (not reported, not stored), so a wrong
  tap loses nothing.
- Not in this change: clearing the stored columns of a branch that is no longer chosen (audit 10.7)
  and per-option branches in JSON (`CheckedWhen` unchanged).

Fixed on the way: `getAnswer(int)` / `setAnswer(int)` addressed the wrong sub-input
(`mSubInputs[i - 1]`); sub-inputs were measured with `getAnswers().length` (null for an unanswered
radio); `GroupInputRBI.setAnswers` left the option chosen before with its answer, so it still won in
`getAnswers()`.

**Why.** Questionnaires have options that each lead to different follow-up questions.

**Affects.** Unit tests in `GroupInputRadioCheckedTest`. Demo section "Inputs", G18, uses branches.

---

## 2026-12-01 — Priority is rendering JSON forms and storing data; rules and code meanings decided in outline

**Decision.**

- The project is built in phases. The current phase is **rendering a JSON form and storing its
  data**. The answers-as-a-tree and rules plans (`docs/plans/ANSWER_TREE.md`,
  `docs/plans/RADIO_CHECKED_PER_OPTION.md`) are parked until then.
- The framework is changed for **future projects**; past apps (LFS, HBS, HIES, Drug Use Survey) do
  not have to keep working with new versions.
- Validation rules, checks and skips come from the section map (Java) or, for JSON sections, from
  the JSON form; the one generic `JsonBasedQuestionnaireMap` applies them.
- The portal team has not defined a syntax for checks yet. We use **our own terminology and JSON
  format** for now and change it when they provide theirs.
- **Codes differ per survey**, also for the same question, so the framework never contains a survey's
  codes. The meaning of a code (head, spouse, male, ...) is **declared on the question itself**: each
  option of e.g. the roster's relationship question is created with its code and its meaning.

**Why.** A working JSON form end to end (render, store, sync) comes first; rules need the answer
model, and the portal's rule syntax is not known yet.

**Affects.** Codes currently in the modules (relationship and gender labels in `MetaManifestBase`,
head = 1 in `RosterSectionFragment` / `RosterActivity`, `HouseholdRosterSection` getters, survey
messages in `ErrorStatementsBase`) are to be removed when the code meanings are built.

---

## 2026-11-13 — Drug Use Survey: checks between questions are added; the form is followed strictly

**Decision.** This replaces "no checks between questions for now" (2026-11-12).
- The app adds no question of its own and follows the printed skips. (4.8) is therefore shown
  for all five medicines, also for one that is not ticked.
- Checks C1-C9 refuse an answer that does not fit an earlier one (list in
  `drug-use-survey/docs/FORM_OUTLINE.md`). Roster plausibility checks (ages of parents and
  children, marriage age) are left out.
- C10: when Section 4 or 8 is stored and a member no longer has a Yes in (4.3)/(8.3), the
  member's Section 9 and 10 entries are marked deleted (`status = 0`); they become active again
  if the member qualifies again. Nothing is removed.
- Names and names of "other" substances are validated (`TextRules`).

**Why.** The user asked for the conditional checks of the form and relevant validators, said the
questionnaire must be followed strictly, chose "mark them deleted" for leftover entries and
"show (4.8) for all 5", and asked to leave the roster plausibility checks out.

**Affects.** A check blocks the enumerator until the answer is corrected; the framework has no
warning. Rules live in `pk.gov.pbs.dus.rules` (plain Java, unit tested). Entries made before
(4.8) was required for all medicines cannot be completed until (4.8) is answered.

---

## 2026-11-12 — Drug Use Survey: (11.1) is asked of members who ever used a substance

**Decision.** Section 11 is asked of every eligible member, but (11.1) "What is the reason
behind your drug use?" only of a member with at least one substance ticked in (4.1) or (8.1),
also when the use was more than 12 months ago. The other members start at (11.2). (11.1) is a
check box question with fields `s11c1_1` ... `s11c1_5` (question index `s11c1_`).

**Why.** The form does not say who gets (11.1), and a member who never used a substance cannot
answer it. The user chose "anyone who ever used" over "recent users only" and "everyone,
optional".

**Affects.** `SubstanceUsers` reads the stored Sections 4 and 8 for this and for the member
limit of Sections 9 and 10, so those sections should be filled first.

---

## 2026-11-12 — A save keeps the stored entry; only clearing the form forgets it

**Decision.** In the section fragments a successful save keeps the stored model as the resume
model (`rememberStoredEntry`). The resume model, the roster's current member and the iterative
section's iteration number are cleared only in `forgetCurrentEntry()`, which is called when
the form is cleared for a different, new entry (`repeatSection()`, switching the member in an
iterative section). The old `ActivitySection*` classes in FormBuilder keep their behaviour.

**Why.** A save followed by staying in the section ("Go to next section" in the last section,
"Previous Section" in the first) made the next save insert again: a duplicate member in the
roster, "save failed" on every tab in other sections (audit §3.13). The user approved the plan
and chose to leave the old activity classes untouched.

**Affects.** Apps on the section fragments (tds-dev-app, Drug Use Survey). `forgetCurrentEntry()`
and `rememberStoredEntry()` are new protected methods; no existing signature changed. A
subclass that clears the form for a new entry by itself must call `forgetCurrentEntry()`.

---

## 2026-11-12 — Drug Use Survey: a question that controls a skip is a critical question

**Decision.** Every question whose answer decides whether a later question is asked is inserted
with `.setCritical()` (18 questions in Sections 2, 3, 9 and 10 so far; the same for later
sections). Section 10 also has the member limit of Section 9.

**Why.** Seen on the emulator: a normal question can be unlocked and changed in place, the later
questions stay on the form, and their answers stay in the stored row although they are now
skipped (10.1 = No with 10.2-10.5 filled). A critical question can only be changed by
restarting the section from it, which removes those answers. The user chose this over leaving
the sections as they were or changing FormBuilder.

**Affects.** Changing such an answer needs a long press on the lock, and the later questions
are asked again (old answers are shown; each needs "next"). A framework change that re-checks
later questions after any changed answer would remove this cost; not planned now.

---

## 2026-11-12 — Drug Use Survey: Section 9 is about one primary substance and only for recent users

**Decision.** Section 9 (drug dependence) is asked once per member, about the substance the
member names as the primary one (`s9c0`, codes 1-20 in the order of the substance list), not
once per substance. Only eligible members with code 1 in (4.3) or (8.3) are offered in the
section (`RecentSubstanceUserCriteria`, through `getMemberEligibilityCriteria`).

**Why.** The printed section asks about "ONE substance" and tells members without code 1 in
(4.3)/(8.3) to skip it. Proposed as the recommended option; the user continued with "next".

**Affects.** `MemberDrugDependence` has one row per such member. Who is offered depends on the
stored Sections 4 and 8, so Section 9 should be filled after them.

---

## 2026-11-12 — Drug Use Survey: a grid section is one group question with a check input per substance

**Decision.** The substance grids (Sections 4-9) are built as one group question. Each
substance is a check input; its other columns are sub-questions that show only when it is
ticked (ticked = "ever used" yes, stored 1; not ticked stored 2). Printed skips inside a row
are nested radio-checked inputs. Stored as one row per member, fields `s<section>c<column>_<row>`.

**Why.** The user's design: it follows the paper grid, shows only what applies, and uses the
framework's existing check inputs (`giChecked`, `giRadioChecked`).

**Affects.** A column that the paper asks even when "ever used" is No (4.8) is asked only for
ticked substances.

---

## 2026-11-12 — Drug Use Survey: sub-columns get a letter; code lists use annex questions

**Decision.**

- A sub-column is named with a letter: (2.1.1) is `s2c1a`, (3.11.2) is `s3c11b`. Section 2's
  first names (`s2c1_1`, ...) were changed to this (`MemberGeneralInfo` version 2). A grid row
  keeps `_<row>` (`s4c1_1`).
- Questions answered from the questionnaire's code lists (conditions, medicines) are annex
  questions. `CodeLists` holds the two lists and copies them into the framework's `Annexure`
  table. Codes are stored as text ("01", "011").

**Why.** Option labels are `<index>_<code>`; `s3c6_1` would be the label of option 1 of (3.6)
and of sub-column (3.6.1) at the same time.

**Found in the tools.** A bracket in a UI step (SQL `count(*)`) stopped `ui.bat` and
`watch.bat`; `ui.bat` no longer puts step text inside `( )` blocks.

---

## 2026-11-12 — Training builds never sync

**Decision.** `SyncScheduler.onStartJob()` (TDS) ends at once when `TdsConfig.isTrainingMode()`
is true. Every sync job goes through it (forms, listing, new options, candidate tables,
version notice), so a training build sends nothing to the server. Production is unchanged.

**Why.** A training login has no real account. When a "specify" option was used, the new
option was sent to the server, the server answered "unauthenticated request denied", and
`SyncScheduler` passed that answer to `ExceptionReporter.handle`, which rethrows in debug
builds: the app crashed at every start. This closes the open point "training builds still
call the real server" (2026-11-11).

**Not changed.** The jobs are still scheduled in training builds; they just do nothing.
Other server calls outside `SyncScheduler` were not reviewed. In production a refused request
is still reported as an exception.

---

## 2026-11-12 — Drug Use Survey: every member aged 15-64 is asked; no cross-question checks yet

**Decision.**

- For now all household members aged 15 to 64 are eligible for the sections after the roster.
  The questionnaire's single "selected member" (selection grid, items a-d) is not used yet.
- Checks between questions are not implemented for now. Each question only checks its own
  answer (required, number range).

**Affects.** Sections 2 onwards are member sections limited to eligible members
(`getMemberEligibilityCriteria()`, eligible = `s1c9` is not null). If one member is selected
later, only the eligibility rule changes.

---

## 2026-11-12 — Drug Use Survey: column names by question number; column 1.9 is calculated

**Decision.**

- Variables (database columns) are named by section and column of the questionnaire:
  `s1c2` is column (1.2). This applies to all sections.
- Section 1 is the household roster (`HouseholdRoster`). Column (1.9), the personal number of
  an eligible member (aged 15-64, counted from the oldest), is not asked. `RosterFragment`
  calculates it for the whole household after a member is stored or deleted
  (`EligibleMembers.number`, unit tested).
- Later member sections will show only eligible members through
  `getMemberEligibilityCriteria()` (eligible = `s1c9` is not null).
- How the one selected member is chosen (the "selection grid") is decided later.

**Why.** Question numbers match the printed form and the data processing side, and they work
for the large substance grids of Sections 4-9.

**Found in the framework.** `RosterSectionFragment` does not call `onSectionModelStored()`
(household and iterative sections do), so the app overrides `extractStoreSectionModel` and
`updateStoreSectionModel` instead. `STATUS_UPDATED_FOR_RESYNC` (11) is not public, so the
app repeats the value. `addLabelPlaceholder(questionIndex, placeholderName)` has no Javadoc
and its argument order is easy to get wrong.

---

## 2026-11-12 — New app project `drug-use-survey` uses the modules of `tds-dev-app`

**Decision.** The Drug Use Survey app is a second Gradle root, `drug-use-survey`, next to
`tds-dev-app` (app id `pk.gov.pbs.dus`, training build `pk.gov.pbs.dus.training`). It has no
copy of the framework: `settings.gradle.kts` points at `../tds-dev-app/modules`.

- The module build output is redirected to `drug-use-survey/build/modules`, so building the
  new app never writes into `tds-dev-app`.
- The helper scripts work on the project named in `tools/project.txt`; without that file
  they work on `tds-dev-app` as before.
- `android:allowBackup` is off in the new app: collected survey data must not go into a
  personal cloud backup. (`tds-dev-app` still has it on.)
- It starts with no sections; they are added from the questionnaire.

**Why.** One copy of the framework: uncommitted framework work is available to the new app
and a fix reaches both apps. Own git submodules (as LFS has) were the alternative; they only
get what is committed and pushed.

**Affects.** `drug-use-survey` builds only with `tds-dev-app` beside it. Before the app is
released it should get its own submodules pinned to released module versions.

---

## 2026-11-12 — A resumed section always moves to its last restored question

**Decision.** `SectionFragment.resumeSection()` (TDS) now moves to the last restored question
after restoring an entry (`quickScrollTo`, which also hides the top container), as
`changeCurrentMember` and `changeCurrentIteration` already did.

**Why.** After a resume, the next question (or the "Section Completed" action question of a
complete entry) is asked by `QuestionnaireAdapter` only when the view of the last restored
question is created, which happens when that question comes on screen. The member and
iterative sections scrolled to it; `resumeSection()` did not. A household section therefore
worked only while all its questions fitted on the screen. Housing (8 questions) stayed at
its top with the top container shown. Because the section never reached its end, leaving it
saved the entry as "opened" (`entryStatus` 1) although it was complete (2).

**Not changed.** `ActivitySection.resumeSection()` (FormBuilder, used by LFS) has the same
gap and is left as it is.

**Open.** Who asks the next question after a resume is still split between the adapter and
the section classes (see 2026-11-11). One owner would remove the dependency on scrolling.

---

## 2026-11-12 — Two ways to build a survey app on TDS: from JSON (ERP) or by hand (LFS, HBS)

**Decision.**

- **ERP app:** everything about a form comes from the JSON received from the portal: labels,
  the database schema (column names and types, from the variables and question types), the
  questionnaire map, the checks and other form information. No label files, model classes or
  map classes are written for a form.
- **Other apps (LFS, HBS and similar):** label files, model classes and questionnaire maps
  are written by hand for each survey form, as today.

The framework supports both; the hand-written way must keep working unchanged.

**Affects.** Storage for JSON forms cannot depend on a model class per section. A plan for
schema-from-JSON storage is to be agreed before it is built.

---

## 2026-11-12 — JSON forms: rule language postponed, own working format for now

**Decision.** Advanced rules in JSON forms (conditions such as "ask if", "jump to" beyond a
simple jump, combined validators and others) are left out on purpose. The rule language and
its terms will be decided in a later phase, when the app is stable and well tested; the
missing rule functionality is built then and the terms are updated.

Until then:

- the goal is to render a received JSON form, create the database for the survey, store the
  answers, sync the data, and the UI around it;
- JSON forms support the simple validators of FormBuilder's `validator` package and simple
  jumps from question to question;
- the JSON format is our own working format (`docs/JSON_FORM_FORMAT.md`). It is not final
  and will change as functionality is added.

**Affects.** Do not add rule keywords to the JSON format (for example an `AskIf` parameter)
before that decision.

---

## 2026-11-12 — JSON forms: more types and options, errors instead of silent skips

**Decision.** `JsonBasedQuestionnaireMap` keeps the existing JSON shape (`JsonQuestion`; an
existing form builds the same questions as before) and

- adds the question types `Header` and `MSI`, the group parts `GridKBI`, `Checked` and
  `RadioChecked`, and the parameters `Filter`, `Jumps`, `Specifiable`, `OptionStart`,
  `CheckedWhen`; `InputType` can combine constants, `ColumnCount` accepts names or numbers
  and `NONE`, `DatumIdentifier` accepts a plain key;
- stops with an `IllegalArgumentException` that names the question when a question cannot be
  built. Before, an unknown type was left out silently and a missing `questionParameters`
  was a `NullPointerException`;
- is built on the fluent builders; the text values are read by `JsonQuestionOptions`;
- can be created from the JSON text alone or from an assets file (`fromAsset`);
- checks the whole form before building the first question (`JsonQuestionOptions.check`), so
  a form with a mistake is refused as a whole and not shown half-built.

The reference form is `../domain/reference/sample_json_form.json`; `SampleJsonFormTest` keeps it readable.

`Validator.construct` (audit §3.11): `optional@RULE` keeps its rule, an unknown rule is an
error, `natural` and `positive` are new. `Validator.withJumps(...)` sets jumps on any
validator.

The format is written down in `docs/JSON_FORM_FORMAT.md`. The demo app's Trips section is now
built from `assets/trips.json`; `MemberTripMap` is the same form in Java.

**Why.** Forms will come from the ERP portal as JSON. Leaving out a question that the app
does not understand collects incomplete data without anybody noticing.

**Affects.** A form with an unknown question type or validation rule now fails where it
used to be accepted. The format is not yet the agreed contract with the portal (Phase 5):
it has no version field, and conditions other than jumps cannot be written in JSON.

**Found on the way (not changed).** `QuestionnaireMap.generateMap()` catches every exception
from `initQuestions`: in a release build a form that fails half-way is logged and shown
truncated. `LabelProvider` calls `Locale.setDefault(...)`, which changes the language of the
whole app.

---

## 2026-11-12 — Demo form opens from the Start Survey screen, in training builds only

**Decision.** `DemoSurveyLauncherActivity` (a second launcher icon in debug builds of the app)
is removed. The demo form is opened with the "Open Demo Enumeration Form" button on
`FormsListingActivity` (Start Survey). The button is `gone` in the layout and is shown only
when `TdsConfig.isTrainingMode()` is true; a production build never shows it, also not a
production debug build.

**Why.** One entry point inside the app, usable for development, training and testing. In a
production build the demo household would be written into the operator's real survey
database, so the button is tied to the training flavor, not to the debug build type.

**Affects.** The demo household is block `111111111`, household 10 (a dummy block of the
training assignments); it was `9999999` / 12 before, so earlier demo entries are not shown.
The `startdemo` step of `tools/ui.bat` is removed.

---

## 2026-11-12 — Fluent builders for questionnaire maps and inputs

**Decision.**

- `QuestionnaireBuilder` has short builder methods next to the `make...` / `prepareGI_...`
  methods. The two families stay: a **question** builder ends with `insert()` (adds the
  question to the map and returns it) or `make()` (only builds it); a **group input** builder
  is passed to `add(...)` of a group question or of another group input, or ends with
  `prepare()`.
  - Questions (`QuestionBuilder`): `kbi`, `rbi`, `cbi`, `si`, `householdMembersSI`, `ai`,
    `ackbi`, `di`, `gi`, `dataInput`.
  - Group inputs (`GroupInputBuilder`): `giKBI`, `giRBI`, `giCBI`, `giDI`, `giAI`, `giACKBI`,
    `giGridKBI`, `giChecked`, `giRadioChecked`.
- Variants became options: `columnCount(...)` replaces the `MultiCol` methods,
  `options(first, last)` the option range, `specify(code, identifier)` (repeatable, or a whole
  map) the shared "specifiable" `HashMap`, `checkedWhen(...)` the predicate, `add` / `addAll`
  the sub-input arrays, `required()` is short for `validator(new RequiredValidator())`.
- The builders call the existing `make...` / `prepareGI_...` methods, so a question built
  either way is the same question. Those old methods are deprecated but keep working.
- Input classes: `KeyboardInput.builder(index)` and `GroupInputSPI.builder(index)` replace
  their constructor overloads (deprecated, still working). Inputs stay mutable; the setters
  remain because maps adjust inputs after building them.
- Names are short and keep the project's abbreviations (KBI, RBI, CBI, AI, ACKBI, GI).

**Why.** The many positional overloads were hard to read and easy to get wrong (two
`KeyboardInput` constructors take the same types in a different order), and the shared
"specifiable" map had to be cleared and refilled before each question.

**Examples.** `../domain/reference/lfs_maps/new*.java` and `../domain/reference/hbs_maps/new*.java` are the LFS and HBS
maps rewritten with the builders, next to the originals. They were converted mechanically and
checked for syntax; they were not compiled against LFS or HBS.

**Not done yet.** Builders for `prepareGI_KBI2x/KBI3x/BtnKBI/CKBI/CKBI_SPI/RatingBar/
CheckedExpenditure...`, `makeRatingInput`, and for the other input classes with many
constructors (`GroupInputKBI2x`, `GroupInputKBI3x`, `GroupInputCheckedKBI_SPI`,
`GroupInputKBI`, ...). Lambda conditions (`preCondition` / `postCondition`) were postponed.

**Found on the way (not changed).**

- `prepareGI_CBI` with a specifiable map does not call `setValue(code)` on the identifier,
  while `prepareGI_RBI` and the question methods do. (Its labels are `index + code`; that is
  the rule for all check boxes, each box being a variable of its own, not an oddity.)
- `KeyboardInput(index, validator)` applies the phone-keyboard rule of `setValidator`, the
  constructors with an input type do not. The builder keeps this as a stated rule: an
  explicit input type wins.
- `prepareGI_KBI(index)` uses `InputType.TYPE_TEXT_FLAG_CAP_WORDS` alone, without
  `TYPE_CLASS_TEXT`.

---

## 2026-11-12 — Database upgrades keep the data: fixed file names, additive upgrade, version = sum of table versions (audit §3.12, §4.1)

**Decision.**

- **File names.** The survey database is `<user name>.db` (the CNIC stays in the name), the
  main database is `Main.db`. No version in the name.
- **Old files.** On first start the newest `<user name>_v<N>.db` / `Main.db_v<N>` is renamed
  to the fixed name (`DatabaseFileAdopter`) and upgraded in place. Other old files are left
  and logged, never deleted. If the rename fails the app stops instead of opening an empty
  database.
- **Version.** Unchanged: the sum of the models' `@Table(version)` (`IMetaManifest.getVersion()`;
  plus `Constants.DATABASE_VERSION` for the main database). Increase a model's version by one
  when that model changes. An explicit single number was tried and dropped: the per-model
  versions are simpler to maintain and show which model changed.
- **Per-model versions.** Each database has a framework table `_model_versions` (model name,
  version). It is compared with the model classes on every open, so the framework knows
  which models changed, also when two changes cancel out in the sum.
- **Downgrade.** A sum also goes down when a model is removed. `onDowngrade` therefore does
  the same safe work as `onUpgrade` instead of refusing to open the database.
- **Upgrade.** `onUpgrade` never drops a table. For every model whose version changed and
  whose table exists it runs `onMigrateModel` (hand-written steps; the app's are in
  `IMetaManifest.onMigrateDatabase(db, model, oldVersion, newVersion)`; `oldVersion` is 0 for
  a database made before versions were recorded) and then `upgradeSchema`: missing tables
  are created, missing columns are added. Additive only: a changed column type or a new
  key/unique column is refused with an error, the upgrade is rolled back and the database
  keeps its old version. Columns removed from a model stay in the table. A new `NOT NULL`
  column without `@Default` is added as nullable.

**Why.** With the version in the file name every model change started a new, empty database
and the collected data became invisible; when the name did not change, `onUpgrade` dropped
every table.

**Affects.**

- No change for app manifests.
- Forgetting to increase a model's version after changing it gives "no such column" at the
  first query; nothing is lost, increase the version to fix it.
- A database made before this change gets its versions recorded on first open, taking its
  tables as they are as the starting point.
- The database names sent with a backup upload (`user_db_name`, `main_db_name`) no longer
  contain `_v<N>`.

---

## 2026-11-11 — Stored values: NULL stays NULL, booleans are 1/0, numbers are locale-independent (audit §3.6–§3.9)

**Decision.**

- Reading one column (`DatabaseUtils.extractFieldFromCursor`, `queryLong`, `queryDouble`)
  returns null for a database NULL, for every type.
- Writing a model (`DatabaseUtils.putColumnValue`) stores a boolean as 1 / 0 and byte arrays
  as bytes; other values are stored as text as before. Reading a boolean accepts 1 / 0 and
  the old text "true" / "false".
- `ValueStore` formats numbers with `Locale.ROOT`. The formats themselves did not change.
- `ValueStore.Zero`, `One`, `Two`, `Empty` are read-only and throw on `setValue`.

**Why.** "Not answered" was read as 0 or false; `true` was stored as text and read back as
false; on a device with another language numbers were stored in a form that could not be
parsed again; changing a shared constant changed it for the whole app.

**Affects.**

- Code that relied on 0 for NULL must handle null. The callers in the modules only read
  `COUNT(*)` and text, which are not affected.
- No data migration: old boolean rows read correctly. SQL that compares a boolean column
  with 1 does not match old rows holding "true".
- `extractFieldFromCursor` throws `IllegalArgumentException` for an unsupported type instead
  of returning null.

---

## 2026-11-11 — Backup archives are signed with the built-in key; unsigned ones need a confirmation (audit §3.5)

**Decision.**

- Backups stay in public storage (`/TDS/<app>/backups/`, Downloads).
- Local and full online backups contain `signature.txt`: HMAC-SHA256 over `user.json` and
  `main.json` (`BackupSignature`), keyed with the existing `Constants.INTEGRITY_CHECK_KEY`.
  No new key was added to the source.
- When `VERIFY_INTEGRITY_ON_BACKUP_RESTORE` is on, a restore is refused if the signature
  does not match. A backup without `signature.txt` (made by an older version) is restored
  only after the user confirms a warning.

**Why.** A plain checksum can be recomputed by whoever edits the files. A built-in key works
today, on every device and without a server change; a per-operator key from the server or a
per-device Keystore key were the stronger alternatives and were not chosen for now.

**Limits.** The key is in a public repository, so the signature stops damage and casual
editing only. Deleting `signature.txt` downgrades the check to the confirmation dialog.
Partial online backups (JSON in the request, no archive) are not signed.

---

## 2026-11-11 — Archives are extracted only through `ZipExtractor` (audit §3.5)

**Decision.** `pk.gov.pbs.utils.ZipExtractor` is the one place that extracts zip archives.
It refuses an entry whose path leaves the extraction folder, an archive with more than 2000
entries, and more than 512 MB of extracted data. `FileManager.DirectoryOperator.decompress()`
delegates to it.

**Why.** Entry names were used as file paths unchecked, so a crafted backup could overwrite
any file of the app, including the survey database.

**Affects.** A rejected archive throws `IOException`; the restore screens already show that
as "Operation Failed". Files extracted before the bad entry stay in the folder. The limits
are constants in `ZipExtractor`; raise them if real backups get close.

---

## 2026-11-11 — Blank query criteria means "no criteria"; blank delete criteria is an error (audit §3.4)

**Decision.** In `ModelBasedDatabaseHelper`, `queryRows`, `queryRowsMapped`,
`queryRowsGrouped` and `getCount` treat a null, empty or spaces-only criteria as absent and
read all rows. `delete(modelClass, criteria)` with a blank criteria throws
`IllegalArgumentException`; deleting all rows stays `delete(modelClass)`.

**Why.** A null criteria became `WHERE null`, which matches nothing, so two backup paths
wrote backups without the main database rows. For reads, "all rows" is what callers meant.
For `delete`, the same reading would silently turn "delete nothing" into "delete everything",
so it fails loudly instead.

**Affects.** Code that relied on a blank criteria returning no rows now gets all rows; none
was found in the modules.

---

## 2026-11-11 — Backup restore: checks stay server-configurable, default on, all-or-nothing (audit §3.3)

**Decision.**

- `VERIFY_USER_ON_BACKUP_RESTORE` and `VERIFY_INTEGRITY_ON_BACKUP_RESTORE` stay in
  `AppConfigurations`, so the server can switch them off for a device. A configuration that
  does not contain them keeps them on (Gson now uses a private constructor that sets both to
  true). Training builds still switch both off.
- `BackupActivity.verifyRow()` runs the two checks independently.
- `restoreVerified()` reads and checks all rows of both files first and writes only if every
  row passed.
- `Table`'s integrity value is calculated from all public fields except `integrityCheck`.

**Why.** Support must be able to restore, for example, another operator's backup on a
replacement tablet, so the switch stays. Before, a missing field meant "off", the integrity
check was skipped whenever the owner check was on, a failing backup had already overwritten
rows, and the integrity value could never be verified because it was part of its own input.

**Affects.** `integrityCheck` ("IC") values change for rows that are saved again. A value
that was calculated once from an empty `integrityCheck` is still valid. If the server checks
"IC", it must leave `integrityCheck` out of the text too.

---

## 2026-11-11 — Training login is off by default and refuses production builds (audit §3.2)

**Decision.** In `activity_login.xml` the "Training Mode" button and the training notice are
`gone`; `LoginActivity` shows them only in a training build. The public `_login()` became the
private `loginForTraining()`, which throws `IllegalStateException` in a production build.

**Why.** Hidden-by-default fails safe: a mistake in the code leaves the button hidden, not
visible. The guard inside the method protects the dummy login even if it is reached another
way.

**Not done.** The code and views are still shipped in the production APK. Stripping them at
build time needs flavors (or a debug/training source set) in the TDS module, not only in the
app. `LoginActivity._login()` was public; no known app calls it.

---

## 2026-11-11 — No automatic login session; training signs in on the login screen (audit §3.1)

**Decision.** `CustomApplicationBase.getLoginPayload()` returns the saved session or null and
never creates one. A training build starts at the login screen like a production build; the
user taps "Training Mode" there to get the dummy session.

**Why.** A getter that silently created and saved a session hid the login state from every
caller. With the login screen, the session has one visible origin, and logout works in
training builds too.

**Affects.** One extra tap after a fresh install or logout of a training build. Existing
installs keep their saved session. `LoginPayload.getDummyPayload()` is deprecated.

---

## 2026-11-11 — Two device ids: IMEI in `DeviceId`, plus new `AndroidId` (audit §5.7, partly)

**Decision.** The app sends two ids wherever it sent the IMEI:

- `DeviceId` / `DeviceID` keeps carrying the IMEI, as before (`SystemUtils.getImei()`). It is
  empty on a device that does not give the IMEI to the app (`SecurityException`, normal on
  Android 10+ for a non-privileged app) or when the phone permission is missing.
- `AndroidId` (new field) carries `Settings.Secure.ANDROID_ID` (`SystemUtils.getAndroidId()`),
  which every device returns.

Both are in `LoginRequest` (login) and `VersionUpdate` (`notify_version_update.php`).
`SystemUtils.getDeviceID()` is deprecated; it returns the IMEI like `getImei()`.

**Why.** The target devices return the IMEI and the server already stores it under
`DeviceId`, so that field must not change meaning. Other devices returned nothing (and since
§2.2 crashed debug builds from the `SyncScheduler` job); `AndroidId` gives them an id too,
without mixing two kinds of id in one field.

**Affects.** The server has to accept and store the new `AndroidId` field. ANDROID_ID changes
on factory reset and differs per app signing key. `LoginRequest`'s constructor has one more
parameter. `getMacAddress()` and the `READ_PHONE_STATE` prompt are unchanged.

---

## 2026-11-11 — Restored questions ask the next question only once

**Decision.** `changeCurrentMember` (`MemberSectionFragment`, `ActivitySectionMember`) and
`changeCurrentIteration` (`IterativeMemberSectionFragment`, `ActivitySectionMemberIterative`)
call `askNextQuestion()` themselves only when no question was restored.

**Why.** When an unfinished entry was reopened, the next question was asked twice: once by
these methods and once by `QuestionnaireAdapter`'s view holder, which asks the next question
when the last restored question is answered. The second call validated the new, still empty
question and showed an "Unable to Proceed" alert.

**Open.** Who asks the next question is still split between the adapter (on bind) and the
section classes. Giving it one owner is a separate task.

---

## 2026-11-11 — One app-wide `CrashHandler`; no more `System.exit` on crash (audit §2.3)

**Decision.** `pk.gov.pbs.utils.CrashHandler` is the only uncaught-exception handler. Utils'
`Application.onCreate()` installs it once. On a crash it:

1. writes a `CRASH` entry to the `ExceptionReporter` log;
2. runs the "last chance save" of the screen in front, if one is registered;
3. passes the crash to the previously installed handler (Android's), so the app closes
   normally and the system sees the crash.

**Section screens.** `ActivitySection` and `SectionFragment` register
`saveOpenEntryBeforeCrash()` in `onResume()` and remove it in `onPause()`. It saves the open
entry; if a question has an unconfirmed answer, it treats it as locked and tries once more.
Fragment sections did not have a crash save before.

**Why.** The old handler was installed by every `ActivitySection`, hid every crash
(`System.exit(0)`, nothing logged), leaked the activity, and could run before the section
was set up.

**Limits.**

- The save is best effort. It can run on a background thread and in a broken state, so it
  may fail; a failure is logged. Proper protection is autosave after each answer (open; it
  needs the save logic reworked first, because saving an entry twice without leaving it
  tries to insert it again).
- The registered save is static state, held only while a section is on screen.
- `System.exit` is still called in `ActivitySection.onActionClickDebug`,
  `MainMenuActivity` and `DebugActivity`; these are not crash paths and were left alone.

---

## 2026-11-11 — `ExceptionReporter` always logs; rethrows only in debug builds (audit §2.2)

**Decision.** `ExceptionReporter.handle(e)` is the app-wide error log. It now:

1. writes the stack trace to logcat;
2. appends an entry (time, thread, device, stack trace) to
   `Android/data/<app>/files/logs/tds_logs.log`;
3. rethrows as a `RuntimeException` in debug builds only. Release builds continue.

**Why.** Before, a debug build threw without logging and a release build logged without any
logcat output. The file was in the root of public storage, which needs the "all files access"
permission and is readable by other apps (audit §4.15).

**Details.**

- The file is capped at 1 MB. The previous file is kept as `tds_logs.1.log`.
- A failure to write the file never throws; it goes to logcat only.
- `ExceptionReporter.getLogFiles()` returns the files for the planned upload to the server.
- The class is now final with a private constructor. `getLogsFileOperator()` is removed.
- The old `tds_logs.log` in the root of public storage is no longer written and is not
  migrated.

---

## 2026-11-11 — `DEBUG_MODE` split into training mode and debug build (audit §2.1)

**Decision.** The hand-edited `Constants.DEBUG_MODE` is removed from Utils, FormBuilder and
TDS. Two build-driven settings replace it, read through `pk.gov.pbs.utils.TdsConfig`:

- **`TdsConfig.isTrainingMode()`**: no login, dummy assignments, field-only checks skipped
  (EB-code and agreement confirmation, backup and data integrity checks, GPS wait override).
  Set by the app's product flavor: `training` or `production`.
- **`TdsConfig.isDebugBuild()`**: errors exposed for developers (`ExceptionReporter`
  rethrows, server backtraces in toasts, verbose logs, "Label not found" text, the developer
  screen, 5-minute sync). Set by the app's `BuildConfig.DEBUG`.

**How it is wired.** `CustomApplicationBase.onCreate()` calls `TdsConfig.init(...)` first,
with values from two new abstract methods the app implements: `_isTrainingMode()` (returns
`BuildConfig.TRAINING_MODE`) and `_isDebugBuild()` (returns `BuildConfig.DEBUG`). Before
`init`, both are false, which is the production-release behavior.

**Why.** One constant did three jobs, lived in a library, and had to be edited by hand before
a field release. A production build could ship with the login bypass on, and trainees got
developer crashes.

**Consequences.**

- The app has four variants. The training flavor has app id suffix `.training` and its own
  name, so it installs beside production and keeps its own database.
- `CustomApplicationBase.isDeveloperMode()` is removed; use `TdsConfig`.
- `SyncService.RESCHEDULE_PERIOD` became `SyncService.getReschedulePeriod()`.
- `TdsConfig` holds set-once static state. This is a deliberate exception to the "no static
  mutable state" rule, because library modules cannot see the app's `BuildConfig`.
- Other apps on TDS must add the two methods and the flavors.

---

## 2026-11-11 — `MetaManifestBase` does the bookkeeping; apps only register sections

**Decision.** An app's manifest now only calls
`registerSection(fragmentClass, modelClass, identifier)` in its constructor, once per section
and in order.

- **`MetaManifestBase` owns the lists.** It stores each section's fragment, model and
  identifier together, so their indexes cannot drift apart. It implements `getModels()`,
  `getSections()` and `getSectionIdentifiers()`.
- **Framework models are automatic.** The models TDS itself needs (`FRAMEWORK_MODELS`) moved
  into the base class. `getModels()` returns section models, then models added with
  `registerModel(...)`, then the framework models.
- **Roster model is found, not declared.** `getRosterModel()` is renamed
  `getHouseholdRosterModel()` (in `IMetaManifest` too). The base class returns the registered
  model that extends `HouseholdRosterSection`, or null. Registering two such models throws.
- **Defaults.** `getFormMenuActivity()` returns null. `getSyncableModels()` is no longer
  abstract and returns the section models; the dev app overrides it to sync nothing.
- **Fail early.** Duplicate sections, models or identifiers, and blank identifiers, throw at
  registration.
- **`getRelationshipLabel`** no longer relies on switch fall-through and returns "" for an
  unknown code instead of throwing.

**Breaking for other apps on TDS.** `getRosterModel()` is renamed, and sections must be
`SectionFragment` classes with `PrimaryModel` models.

---

## 2026-11-11 — One-question-at-a-time UI (concept B) tried and reverted

Concept B (one question per screen, with a section header and a Previous / Next footer) was
built and tested on the emulator on 2026-11-05, then removed at the user's request.

- **Current UI.** Fragment sections use the scrolling question list again, with the toolbox
  (assignment header, spinners, action buttons) in a collapsing app bar. The host,
  `SectionFragmentsActivity`, has the section tab strip again.
- **Removed.** The single-question mode in `QuestionnaireAdapter` / `NavigationToolkit`, and
  the B-only layouts, drawables, menu, style and strings in TDS.
- **Kept.** The manifest merge, the generic host in TDS, `SectionLauncher`, `ResumeRule` and
  the `MetaManifest` static-initialization fix.
- **If B is wanted again.** The mockups are on the "Survey Section Host – UI Concepts"
  canvas. The hidden question cards must drop their margins, or a gap grows above the
  visible card.

---

## 2026-11-05 — Resume restores only up to the last answered question (`ResumeRule`)

**Decision.** `QuestionnaireMap.getResumedQuestions()` now restores the leading questions only
up to the last answered one. An unanswered question that passes validation (no validator or
`OptionalValidator`) is restored only if a later question has an answer. Restoring stops at an
answered-but-invalid question, or just before an unanswered required one. Read-only mode is
unchanged and still shows everything. The logic lives in `core/ResumeRule` and is unit tested
(`ResumeRuleTest`).

**Why.** Before this, every unanswered question without a validator, and every unanswered
optional question, counted as "answered". A new member entry therefore opened with all of those
questions already on screen, and their skip conditions were bypassed.

**Affects all apps on TDS.** Resumed entries no longer pre-show trailing optional questions;
they are asked normally. Retest resume flows in LFS.

---

## 2026-11-05 — One app manifest; all sections are fragments; host lives in TDS

- **One manifest.** `FragmentSectionsManifest` is merged into the app's `MetaManifest`.
  `SECTIONS`, `SECTION_MODELS` and `SECTION_IDENTIFIERS` are aligned by index (checked in the
  constructor). `getModels()` returns the section models first, then the framework models, so
  `getModel(sectionNumber)` stays correct.
- **Generic host.** `SectionFragmentsActivity` moved to `pk.gov.pbs.tds.section_fragments`. It
  is generic: it reads the form context (and an optional resume model) from the intent and the
  sections from the app manifest.
- **One way to open a section.** Use `SectionLauncher.createIntent(...)` to open any section.
  It opens the host for fragment sections and the activity for legacy ones, and passes a resume
  model only if it matches the section's model.
- **Call sites switched.** `FormsListingActivity` and `FormBeginnerActivity` now use
  `SectionLauncher`.
- **Debug entry.** The demo launcher is debug-only (`app/src/debug`,
  `DemoSurveyLauncherActivity`).

---

## 2026-11-04 — Survey sections can run as fragments (`ISectionContext`)

**Decision.** The questionnaire machinery now depends on the interface
`pk.gov.pbs.formbuilder.core.ISectionContext` instead of the `ActivitySection` class.
`ActivitySection` implements it, and the new fragment sections in
`pk.gov.pbs.tds.section_fragments` (TDS module) implement it too. This follows
`docs/SECTION_FRAGMENTS_GUIDE.md`, with these differences:

- There were no section activities in the app module, so the demo was built from scratch
  (models, maps, labels, `FragmentSectionsManifest`, `SectionFragmentsActivity`).
- The demo has its own launcher icon ("Sections Demo"), because the app's `MainMenu` is
  unreachable (LoginActivity always opens TDS's `MainMenuActivity`).
- New fragment code follows `CODING_STYLE.md`: strings are in resources, braces are always
  used, `Integer` values are compared with `Objects.equals`, and transactions are used for
  roster delete. It also checks `isAdded()` in posted callbacks.

**Why.** One activity can host several sections, which the JSON form engine (Phase 5) will need.
The fragments sit in TDS (not FormBuilder) because they need TDS classes (`DefaultViewModel`,
`CustomApplicationBase`, `MemberEligibilityCriteria`), and FormBuilder must not depend on TDS.

**Breaking API change (affects LFS and other apps on TDS).** These signatures changed from
`ActivitySection` to `ISectionContext`:

- `Askable.bindListeners(...)`
- `AskableAdapter.init(...)`
- `Question.initialize(...)`
- the `QuestionnaireManager`, `NavigationToolkit` and `QuestionnaireAdapter` constructors
- `IQuestionnaireManager.getContext()`
- `DefaultQuestionnaireManager(...)`

Apps that override or call these with `ActivitySection` types must switch to `ISectionContext`.
Calls that pass an activity keep working, because `ActivitySection` implements the interface.
Code that needs a real `Context` uses `getAndroidContext()`. Bump the framework version when
releasing.

**Known limitations kept from the activities** (see guide, Part 3):

- bug 2: `FragmentDataDisplay` can't be recreated after rotation or process death
- bug 3: the live form context is not saved on recreation
- bug 8: the members spinner compares positions with member IDs
- bug 13: `LabelProvider` sets the default locale

The activity classes themselves were not changed beyond the interface switch.

## 2026-12-16 — Keep both ways of building sections
The demo app keeps its Java sections (`MetaManifest`, maps, fragments, label files) next to `survey.json`; only the
JSON file is active (`CustomApplication`). Apps will be built both ways, so neither is removed (task 005 step 2
cancelled). Keep both versions of a demo section equal when one changes (`SurveyJsonTest` checks order and models).
Switching: "Open Demo Enumeration Form" asks "JSON form (survey.json)" or "Java form (classes)" each time (all
builds that show the button); the choice is stored in the app's preferences `form_version`, so a section restored
after a restart gets the same version. Framework hook (additive API): `CustomApplicationBase._getFormVersions()` /
`_selectFormVersion(int)`; with fewer than two versions the button opens the form without asking.

## 2026-12-16 — Integrity key (§5.2) and server-address code (11.29) deferred
The ERP server does not check the rows' `integrityCheck`; it is checked on the device only. Moving the key out of the
source (apps set it from `local.properties` via `TdsConfig`, the old key still accepted for stored rows and old
backups) was planned and is deferred. The server-address unlock code is a temporary measure and will be removed in a
future build, so it is not reworked now.
