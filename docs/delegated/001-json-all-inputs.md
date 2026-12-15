# 001 — Every input type in JSON (`JsonBasedQuestionnaireMap`)

- **Owner:** worker · **Branch:** `<agent>/001-json-all-inputs` in `modules/formBuilder` and in the app repo
- **Plan:** `docs/plans/JSON_SECTIONS.md` · **Format today:** `docs/JSON_FORM_FORMAT.md` · **Rules:** `AGENTS.md`
- **Depends on:** nothing. **Needed by:** 003 (the demo sections in `survey.json`) and 004.

## Goal
`JsonBasedQuestionnaireMap` (FormBuilder, `core/`) builds questions from JSON. It supports `Header`, `KBI`,
`RBI`, `CBI`, `SPI`, `MSI`, `Annex`/`AI`, `ACKBI`, `DI`, `GI` and, inside a `GI`, `KBI`, `RBI`, `CBI`, `SPI`,
`Annex`, `ACKBI`, `DI`, `GridKBI`, `Checked`, `RadioChecked`. Add the remaining inputs that hold or show data, so
every section of the demo app can be written in JSON. Read the existing code first: `makeQuestion`,
`generateGroupInput`, `registerLabel`, `registerOptionLabels`, `JsonQuestionOptions` (parameters, `check`).
Use the builder methods of `QuestionnaireMap.QuestionnaireBuilder` (named below) as the Java maps do.

## 1. A constructor from parsed questions
`public JsonBasedQuestionnaireMap(@NonNull JsonQuestion[] questions)` — same checks as the `String` constructor
(null → `IllegalArgumentException`). The `String` constructor calls it after parsing. (Task 004 builds one map
per section from `survey.json`.)

## 2. New types
Labels are registered with `registerLabel` / `getQuestionBuilder().newIndexedLabelWithHint(key, text[, hint])`
under the keys the inputs read. Every new type takes `Validator` (in `validationRules`) like the others.
The example labels are those of the demo section Inputs (`app/src/main/assets/inputs`), so you can compare.

### Top level (`questionType`)
| Type | Builder | JSON → labels / values |
|---|---|---|
| `RatingBar` | `makeRatingInput(index, labels, validator, <variable 2>)` | `questionVariables`: `[question, answer]` (e.g. `["rating","rating1"]`; the answer variable is the model field). `questionOptions`: one label per star → `<question>_1..n`. Parameter `RatingLabel`: the text beside the stars → label `<answer>`. |
| `Data` | `dataInput(index).add(new DataInput(index, value))…insert()` (see `AllInputsMap.inputsWithoutAnswers`) | Shows a value, asks nothing. Parameter `Value` (the code shown, e.g. `"2"`); `questionOptions` = labels `<index>_1..n` (the shown code's label is displayed). |

### Inside a `GI` (`subQuestions`)
| Type | Builder / class | JSON → labels |
|---|---|---|
| `KBI2x` | `prepareGI_KBI2x(index, inputType, validator)` | `questionOptions` (2) → `<index>a`, `<index>b`. `InputType`. Stored: `<index>a`, `<index>b`. |
| `KBI3x` | `prepareGI_KBI3x(index, inputType, validator)` | `questionOptions` (3) → `<index>a..c`. |
| `DualKBI` | `new GroupInputDualKBI(index, inputType, validator)` | `questionOptions` (2) → `<index>a`, `<index>b`. |
| `DoubleDualKBI` | `new GroupInputDoubleDualKBI(index, inputType, validator)` | `questionOptions` (2) → `<index>a`, `<index>b`; parameter `SubLabels` = 2 texts separated by `\|` → hints `<index>a1`, `<index>a2`, `<index>b1`, `<index>b2`. **First fix audit 11.8** (see §3). |
| `SPI3x` | `new GroupInputSPI3x(index, SpinnerInput[3], validators)` | `subQuestions`: exactly 3 `SPI` items (each its variable, statement → `<variable>`, options → `<variable>_1..n`). |
| `RatingBar` | `prepareGI_RatingBar(index, validator, labels)` | `questionOptions` → `<index>_1..n`. |
| `ButtonedKBI` | `prepareGI_BtnKBI(index, inputType, validator, event)` | `questionHintStatement` → hint `_<index>_kbi`. Parameter `ButtonValues` = up to 3 values separated by `\|`; `questionOptions` = their button labels → `<index>_btn`, `<index>_btn_2`, `<index>_btn_3`. The event writes the value of the pressed button into the input (as `AllInputsMap` g9 does). **Fix audit 11.15:** show only as many buttons as values are given. |
| `CheckedKBI` | `prepareGI_CKBI(index, inputType, validator)` | statement → `<index>`; `questionHintStatement` → hint `_<index>_kbi`. |
| `CheckedKBI_SPI` | `prepareGI_CKBI_SPI(index, inputType, options, validator)` | as `CheckedKBI`, plus `questionOptions` → the spinner labels `<index>_1..n`. |
| `ExpenditureKBI4x` | `prepareGI_CheckedExpenditureKBI4x(index, inputType, validator)` | `questionOptions` (4) → units `<index>_1..4`; parameter `Titles` = 4 texts separated by `\|` → `<index>_a..d`. |
| `ExpenditureKBI8x` | `prepareGI_CheckedExpenditureKBI8x(index, inputType, validator)` | `questionOptions` (8) → `<index>_1..8`; `Titles` = 3 texts → `<index>_b..d`. |
| `GridData` | `new GroupInputGridData(index, columnCount, DataInput[])` | Shows values. `questionVariables`: `[grid, cell1, cell2, …]`; `questionOptions` = cell labels (same order); parameter `Values` = cell values separated by `\|`. `ColumnCount`. |
| `Section` | `new GroupInputSection(index, GroupInput[], validator)` | `subQuestions` (any group part) shown as one block. |

**Not in JSON (decision 4):** `ButtonInput`, `ButtonProgressInput`, `QuestionButtonGroup`, `GroupInputGridButton`
(they run Java code). If the JSON names one, refuse it with a clear message ("… runs an action; not supported in JSON").

Unknown or missing pieces are an `IllegalArgumentException` that names the question (`JsonQuestionOptions.describe`)
— same style as today; `JsonQuestionOptions.check` must check the new types too (required options count,
`ButtonValues` / `Titles` / `SubLabels` / `Values` counts, `SPI3x` has 3 `SPI` parts).

## 3. Audit fixes that belong here
- **11.8** `GroupInputDoubleDualKBI` cannot be used: its four keyboard inputs are created without the validator
  (a required question passes empty) and the question showed no fields on the T80 (demo G13). Make it show its four
  fields and validate them; keep its stored fields (`<index>a1`, `a2`, `b1`, `b2` — check the class).
- **11.15** `GroupInputButtonedKBI` always shows three buttons: show only the buttons that have a label.
Mark both in your result file; the architect updates the audit.

## 4. Docs for the architect
Do not edit `docs/`. Put the new rows of `docs/JSON_FORM_FORMAT.md` (types and parameters, same table style) in
your result file; the architect copies them.

## 5. Tests (plain JUnit, FormBuilder `src/test`)
Building `Question`s needs Android views, so test what can run on the JVM:
1. `JsonQuestionOptionsTest` (or a new `JsonAllInputsTest`): for every new type, a valid question passes
   `check`, and each mistake is refused with a message naming the question: missing options, wrong count of
   `ButtonValues` / `Titles` / `SubLabels` / `Values`, `SPI3x` with 2 parts, an action button type.
2. Parsing helpers you add (e.g. splitting `ButtonValues`) — each with tests.
3. `GroupInputDoubleDualKBI`: required validator refuses empty parts (a test like `GroupInputCheckedTest`).
4. A test resource `src/test/resources/all_inputs.json` with one question of every type (old and new) that
   passes `check` and is read by `new JsonBasedQuestionnaireMap(String)` without an exception.

## 6. Emulator check (end to end)
Write `app/src/main/assets/inputs.json`: the questions of the demo section **Inputs** as a JSON array (from
`AllInputsMap` + the labels in `assets/inputs`), every input except the action buttons. In `AllInputsFragment`
build the map with `JsonBasedQuestionnaireMap.fromAsset(requireContext(), "inputs.json")` (like
`MemberTripsFragment`). On the emulator answer every question of Inputs; read the stored row
(`adb -s emulator-5554 shell run-as pk.gov.pbs.tds_dev.training ...`, database in `databases/`) and compare
with the same answers given through the Java map (switch back to compare, then leave the JSON map in place).
Note any difference in the result file. The model `AllInputs` must not change.

## Done when
- Build and all unit tests pass (FormBuilder, TDS, app); new tests listed in the result file.
- Every new type works on the emulator in the Inputs section (screenshots or the stored row in the result file).
- Branches pushed to `origin` in `modules/formBuilder` and the app repo; result file on the app branch.
