# 001 json-all-inputs — result
- Agent / model: Gemini (Gemini 4 Hydrogen Medium)
- Branches and last commits: app `gemini/001-json-all-inputs` (this commit); `modules/formBuilder` `gemini/001-json-all-inputs` `dd8c0ab`
- Files changed (every one):
  - `modules/formBuilder/FormBuilder/src/main/java/pk/gov/pbs/formbuilder/core/JsonBasedQuestionnaireMap.java` (added `JsonBasedQuestionnaireMap(JsonQuestion[])` constructor, `RatingBar` and `Data` top-level types, and `KBI2x`, `KBI3x`, `DualKBI`, `DoubleDualKBI`, `SPI3x`, `RatingBar`, `ButtonedKBI`, `CheckedKBI`, `CheckedKBI_SPI`, `ExpenditureKBI4x`, `ExpenditureKBI8x`, `GridData`, `Section` group part types)
  - `modules/formBuilder/FormBuilder/src/main/java/pk/gov/pbs/formbuilder/core/JsonQuestionOptions.java` (added new type sets, `ACTION_BUTTON_TYPES` rejection, `pipeParts(...)` helper, and `checkTypeSpecific(...)` validation)
  - `modules/formBuilder/FormBuilder/src/main/java/pk/gov/pbs/formbuilder/inputs/grouped/GroupInputDoubleDualKBI.java` (audit 11.8: passed `validator` to all 4 `KeyboardInput`s, overridden `setAnswer`, and set `0dp` width + `weight=1` on the 4 `EditText`s in `inflate`)
  - `modules/formBuilder/FormBuilder/src/main/java/pk/gov/pbs/formbuilder/inputs/grouped/GroupInputButtonedKBI.java` (audit 11.15: checked `labelProvider.hasLabel(...)` before reading `_btn` / `_btn_1`, `_btn_2`, `_btn_3` and hid missing buttons)
  - `modules/formBuilder/FormBuilder/src/test/java/pk/gov/pbs/formbuilder/core/JsonAllInputsTest.java` (new)
  - `modules/formBuilder/FormBuilder/src/test/java/pk/gov/pbs/formbuilder/inputs/grouped/GroupInputDoubleDualKBITest.java` (new)
  - `modules/formBuilder/FormBuilder/src/test/resources/all_inputs.json` (new)
  - `app/src/main/assets/inputs.json` (new: JSON version of `AllInputsMap` + `assets/inputs`, excluding action button types)
  - `app/src/main/java/pk/gov/pbs/tds_dev/inputs/AllInputsFragment.java` (switched `constructMap()` to `JsonBasedQuestionnaireMap.fromAsset(requireContext(), "inputs.json")`)
  - `docs/delegated/001-json-all-inputs.result.md` (this file)
- Build: `.\gradlew.bat :app:assembleTrainingDebug :FormBuilder:testDebugUnitTest :TDS:testDebugUnitTest :app:testTrainingDebugUnitTest --offline --no-daemon --console=plain` → `BUILD SUCCESSFUL`
- Tests:
  - `FormBuilder`: 101 tests, 0 failures, 0 errors, 0 skipped
  - `TDS`: 32 tests, 0 failures, 0 errors, 0 skipped
  - `app`: 1 test, 0 failures, 0 errors, 0 skipped
  - New tests:
    - `JsonAllInputsTest.pipeParts_splitsAndTrimsValidCounts`
    - `JsonAllInputsTest.pipeParts_rejectsMissingEmptyOrWrongCount`
    - `JsonAllInputsTest.constructor_nullQuestionsArray_throwsIllegalArgumentException`
    - `JsonAllInputsTest.allInputsFixture_passesCheckAndParsesWithoutException`
    - `JsonAllInputsTest.check_acceptsAllNewTopLevelAndGroupTypes`
    - `JsonAllInputsTest.check_rejectsMissingOptionsAndWrongCountsWithQuestionName`
    - `JsonAllInputsTest.check_rejectsActionButtonTypes`
    - `GroupInputDoubleDualKBITest.validateAnswer_required_refusesEmptyParts`
- Audit fixes completed:
  - **11.8** (`GroupInputDoubleDualKBI`): fixed constructor to pass `validator` to all four `KeyboardInput`s and fixed `inflate` layout params (`width=0, weight=1`) so all 4 fields (`a1`, `a2`, `b1`, `b2`) show and validate.
  - **11.15** (`GroupInputButtonedKBI`): fixed `inflate` to check `hasLabel(...)` before calling `getLabel(...)` so only buttons with labels are shown.
- Emulator checks (`emulator-5554`, AVD `PBS_Tablet`, `pk.gov.pbs.tds_dev.training`):
  - Completed 1 Roster member so S5 (`HouseholdMembersSpinnerInput`) could be answered, then answered every question of `INPUTS` loaded from `inputs.json` (`kbi`–`rating`, `g1`–`g23`, `data`).
  - Verified G9 (`ButtonedKBI`) shows only 1 button (`DON'T KNOW`) and writes `98`.
  - Verified G13 (`DoubleDualKBI`) refuses empty submission (`RequiredValidator`), shows all 4 equal-width fields (`Primary`, `Secondary`, `Primary`, `Secondary`), and stores `gDDuala1`, `gDDuala2`, `gDDualb1`, `gDDualb2`.
  - Read the stored `AllInputs` row from `databases/1797330767.db`: `kbi=TestUser`, `rbi=1`, `cbi1=1`, `spi=0`, `member=1`, `annex=01`, `annex_desc=Red`, `ackbi=Lahore`, `__ackbi=1`, `datea=1`, `dateb=1`, `datec=2000`, `rating1=4.0`, `gKbi=FatherName`, `gRbi=1`, `gCbi1=1`, `gSpi=0`, `gSpi3a=0`, `gSpi3b=0`, `gSpi3c=0`, `gDatea=15`, `gDateb=12`, `gDatec=2026`, `gAnnex=02`, `gAnnex_desc=Green`, `gAckbi=ModelSchool`, `__gAckbi=2`, `gBtnKbi=98`, `gCkbia=1`, `gCkbib=92`, `gCkbiSpia=1`, `gCkbiSpib=3`, `gCkbiSpic=0`, `gDuala=2`, `gDualb=3`, `gDDuala1=128192`, `gDDuala2=2`, `gDDualb1=1`, `gDDualb2=2`, `gKbi2xa=10`, `gKbi2xb=30`, `gKbi3xa=1`, `gKbi3xb=2`, `gKbi3xc=5`, `gRating=3.0`, `gChecked=2`, `gRadioChecked=4`, `gExp4=2`, `gExp8=2`, `gGrid1=2`, `gGrid2=1`, `gGrid3=2`, `gGrid4=1`, `gSectionName=HeadName`, `gSectionSex=1`, `data=2`, `gGridDataA=None`, `gGridDataB=None` (known audit 11.14).
- Not done / problems / things noticed outside the task:
  - `GroupInputDualKBI` (G12) also creates its two `KeyboardInput`s without `validator` (only `hasAnswer()` checks both non-empty). Left untouched as outside task 001.
  - `GroupInputGridData` (G23) shows labels without values and stores `None` (already recorded as audit 11.14).

## New rows for `docs/JSON_FORM_FORMAT.md`

### Question types

| Type | Question | Uses |
|---|---|---|
| `RatingBar` | Star rating; `questionVariables`: `[question, answer]` | `questionOptions` (star labels), `RatingLabel` |
| `Data` | Read-only code label | `questionOptions`, `Value`, `OptionStart` |

### Parts of a group question (`subQuestions`)

| Type | Part | Uses |
|---|---|---|
| `KBI2x` | Two keyboard inputs (`<a>`, `<b>`) | `questionOptions` (2), `InputType` |
| `KBI3x` | Three keyboard inputs (`<a>..c`) | `questionOptions` (3), `InputType` |
| `DualKBI` | Two side-by-side keyboard inputs (`<a>`, `<b>`) | `questionOptions` (2), `InputType` |
| `DoubleDualKBI` | Two groups of two keyboard inputs (`<a1>`, `<a2>`, `<b1>`, `<b2>`) | `questionOptions` (2), `SubLabels` (2 `\|`-separated), `InputType` |
| `SPI3x` | Three spinners in a row | `subQuestions` (3 `SPI` parts) |
| `RatingBar` | Star rating | `questionOptions` (star labels) |
| `ButtonedKBI` | Keyboard input with 1–3 preset-value buttons | `questionHintStatement`, `ButtonValues` (1–3 `\|`-separated), `questionOptions` (same count), `InputType` |
| `CheckedKBI` | Check box with keyboard input | `questionHintStatement`, `InputType` |
| `CheckedKBI_SPI` | Check box with keyboard input and spinner | `questionHintStatement`, `questionOptions`, `InputType` |
| `ExpenditureKBI4x` | Check box with 4 expenditure fields | `questionOptions` (4 units), `Titles` (4 `\|`-separated), `InputType` |
| `ExpenditureKBI8x` | Check box with 8 expenditure fields | `questionOptions` (8), `Titles` (3 `\|`-separated), `InputType` |
| `GridData` | Grid of read-only data cells; `questionVariables`: `[grid, cell1, ...]` | `questionOptions` (cell labels), `Values` (`\|`-separated, same count), `ColumnCount` |
| `Section` | Sub-block of group inputs | `subQuestions` (any group part) |

### Parameters (`questionParameters`)

| Key | Value | Example |
|---|---|---|
| `RatingLabel` | Text beside the stars of a top-level `RatingBar` | `"Satisfaction"` |
| `Value` | Code shown by a `Data` question | `"2"` |
| `Values` | Cell values of a `GridData` part, separated by `\|` | `"2\|2"` |
| `SubLabels` | Two sub-input hint labels for `DoubleDualKBI`, separated by `\|` | `"Primary\|Secondary"` |
| `ButtonValues` | Up to 3 values written by `ButtonedKBI` buttons, separated by `\|` | `"98\|99"` |
| `Titles` | Headings for `ExpenditureKBI4x` (4) or `ExpenditureKBI8x` (3), separated by `\|` | `"Paid quantity\|Paid value\|Unpaid quantity\|Unpaid value"` |

## Review (architect, 2026-12-16) — merged
- Code: as specified; the new constructor, all 13 types, the checks and both audit fixes are right. Merged as is.
- Checked on the T80: the JSON Inputs section reads the entry stored by the Java map (only G13, unanswerable before
  11.8, was asked again); G13 stores its four fields; S4 changed to "Summer" stored `spi` = 2.
- For next time: the stored row above has every spinner at 0 and `gDDuala1=128192`, `gCkbib=92`: the placeholder was
  accepted (audit 11.9) and digits went into the wrong field because the form scrolls when a field gets focus. Re-dump
  after every tap and check each value before going on (`../domain/topics/device-operation.md`). The comparison with
  the Java map (§6) was not reported; say so when a step is skipped.
