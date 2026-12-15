# JSON form format (FormBuilder)

How a section's questions are written in JSON and built by
`pk.gov.pbs.formbuilder.core.JsonBasedQuestionnaireMap`.

**Status:** this is our own working format, used while the app is being built. It is not
final and will change as functionality is added. The goal for now is to render a received
JSON form, create the survey database, store the answers and sync them. The rule language
and its terms (conditions such as "ask if", "jump to" and others) will be decided in a later
phase, once the app is stable and tested; until then only the simple validators of the
`validator` package and simple jumps from question to question are supported.

Examples:

- `assets/sample_json_form.json`: the reference form (one question of each basic type and a
  group question). A copy is in FormBuilder's `src/test/resources`; `SampleJsonFormTest`
  checks that every question, parameter and rule in it can be read.
- `tds-dev-app/app/src/main/assets/trips.json`: the Trips section of the demo app, which
  runs from this file.

## Use

```java
QuestionnaireMap map = new JsonBasedQuestionnaireMap(json);                      // JSON text
QuestionnaireMap map = JsonBasedQuestionnaireMap.fromAsset(context, "trips.json"); // assets file
```

The whole form is checked before the first question is built. A question that cannot be
built (unknown type, missing variable, unreadable parameter or rule) refuses the form with an
error that names the question. Nothing is skipped silently and no form is shown half-built.

### A whole survey in one file

All sections of an app can come from one file (`app/src/main/assets/survey.json` in the dev app): a list of
sections, each with its type (`household`, `roster`, `member`, `iterativeMember`), model, optional member
eligibility and iteration label, and its questions in the format below. The app returns
`JsonMetaManifest.fromAsset(context, "survey.json")` as its manifest; one activity (`JsonSectionsActivity`) shows
every section. Fields and rules: `docs/plans/JSON_SECTIONS.md` ("File format"); topic `docs/topics/json-sections.md`.
The dev app keeps its Java sections too; "Open Demo Enumeration Form" asks which version to open.

## Variables and storage

For the ERP app the database schema will be taken from the JSON itself (column names from
the variables, column types from the question types); that is still to be built. Today
answers are stored in a model class, by variable name, so the model needs these fields:

- one field per question, named like its first variable;
- `CBI`: one field per check box, `<variable><code>` (`subject1`, `subject2`, ...), not one
  field for the question;
- `Annex`: `<variable>` for the code and `<variable>_desc` for the text;
- a specifiable option: `__<variable>` for the specified text;
- a variable must be usable as a Java field name. `class` in the sample form is a reserved
  word in Java, so that question cannot be stored in a model class as it is.

## A question

The form is a JSON array of questions.

| Field | Meaning |
|---|---|
| `questionVariables` | Array of text. The first is the index of the question (and the model field). Required. |
| `questionType` | See the tables below; case does not matter. Required. |
| `questionStatement` | The question text. May contain placeholders such as `{:name}`. |
| `questionHintStatement` | Hint text. Optional. |
| `questionOptions` | Array of option labels, for option questions. Codes count up from 1 (or `OptionStart`). |
| `questionParameters` | Object, text to text. See "Parameters". Keys are matched without regard to case. |
| `validationRules` | Object, text to text. Key `Validator`. See "Validation rules". |
| `subQuestions` | Array of questions: the parts of a `GI`, `Checked` or `RadioChecked`. |

```json
{
  "questionVariables": ["purpose"],
  "questionType": "RBI",
  "questionStatement": "What was the main purpose of the trip?",
  "questionOptions": ["Visiting family", "Work", "Health", "Other"],
  "questionParameters": { "ColumnCount": "NONE", "Jumps": "4:satisfaction" },
  "validationRules": { "Validator": "required" }
}
```

## Question types

| Type | Question | Uses |
|---|---|---|
| `Header` | A heading between questions | `questionStatement` |
| `KBI` | Keyboard input | `InputType`, `Filter` |
| `RBI` | Radio buttons (one answer) | `questionOptions`, `ColumnCount`, `Specifiable`, `OptionStart` |
| `CBI` | Check boxes (several answers); each box is its own variable `<index><code>` | `questionOptions`, `ColumnCount`, `Specifiable`, `OptionStart` |
| `SPI` | Spinner (drop-down list) | `questionOptions`, `OptionStart` |
| `MSI` | Spinner listing the household members | |
| `Annex` (or `AI`) | Search in a code list | `DatumIdentifier` |
| `ACKBI` | Keyboard input with suggestions | `DatumIdentifier` |
| `DI` | Date (day, month, year) | |
| `GI` | Group question | `subQuestions` |
| `RatingBar` | Star rating; `questionVariables`: `[question, answer]` | `questionOptions` (star labels), `RatingLabel` |
| `Data` | Read-only code label | `questionOptions`, `Value`, `OptionStart` |

All of them take `Validator`, `Jumps` and `Critical`, except `Header`.

## Parts of a group question (`subQuestions`)

| Type | Part | Uses |
|---|---|---|
| `KBI` | Keyboard input | `InputType`, one `Filter` |
| `RBI` | Radio buttons | `questionOptions`, `ColumnCount`, `Specifiable`, `OptionStart` |
| `CBI` | Check boxes | `questionOptions`, `ColumnCount`, `Specifiable`, `OptionStart` |
| `SPI` | Spinner | `questionOptions` |
| `Annex` (or `AI`) | Search in a code list | `DatumIdentifier` with a key |
| `ACKBI` | Keyboard input with suggestions | `DatumIdentifier` |
| `DI` | Date | |
| `GridKBI` | Grid of keyboard inputs. The variables after the first are the cells; `questionOptions` are their labels, in the same order | `ColumnCount`, `InputType`, one `Filter` |
| `Checked` | A check box that opens its `subQuestions` when checked | `subQuestions` |
| `RadioChecked` | Radio buttons that open sub-questions for certain answers: each option its own (`ShownWhen` on the sub-questions), or one set for some options (`CheckedWhen`) | `questionOptions`, `ColumnCount`, `CheckedWhen`, `subQuestions` |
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

### Example: each option its own follow-up (`ShownWhen`)

```json
{
  "questionVariables": ["g_stay"], "questionType": "GI",
  "questionStatement": "Where did {:name} stay during the trip?",
  "subQuestions": [{
    "questionVariables": ["stay"], "questionType": "RadioChecked", "questionStatement": "Place of stay",
    "questionOptions": ["Hotel", "With relatives", "Other"],
    "validationRules": { "Validator": "required" },
    "subQuestions": [
      { "questionVariables": ["stay_cost"], "questionType": "KBI", "questionStatement": "Cost per night (rupees)",
        "questionParameters": { "InputType": "TYPE_CLASS_NUMBER", "ShownWhen": "1" } },
      { "questionVariables": ["stay_relation"], "questionType": "KBI", "questionStatement": "How are they related?",
        "questionParameters": { "ShownWhen": "2" } }
    ]
  }]
}
```

Option 3 ("Other") has no follow-up. Give the `RadioChecked` a `questionStatement` too: without it a
debug build shows "Label not found" above the options (audit 11.12). Stored: `stay` (the code), `stay_cost`, `stay_relation`; the
columns of an option that is not chosen are stored empty. Used in the dev app (`assets/trips.json`).

## Parameters (`questionParameters`)

| Key | Value | Example |
|---|---|---|
| `InputType` | `android.text.InputType` constants, joined with `\|`. Default: text. | `"TYPE_CLASS_NUMBER"`, `"TYPE_CLASS_TEXT\|TYPE_TEXT_FLAG_CAP_WORDS"` |
| `ColumnCount` | `SINGLE`, `DOUBLE`, `TRIPLE`, `QUADRUPLE`, `QUINTUPLE` or `1`-`5`. Default: `DOUBLE`. `NONE` shows the options of an `RBI` / `CBI` question as a plain list. | `"TRIPLE"` |
| `Filter` | Keyboard filters by name, several separated by `;`: `DecimalNumber:<places>`, `MultiDecimalNumber`, `IntegersWithChars:<chars>`, `DecimalsWithChars:<chars>`, `AlphaNumericWithChars:<chars>`, `AlphabetsWithChars:<chars>`, `EasyEmail`. The characters after the colon are allowed in addition; a space counts. | `"DecimalNumber:2"`, `"AlphabetsWithChars: .-"` |
| `Jumps` | `<answer>:<question>`, several separated by `;`. `<from>-<to>:<question>` for a range of answers, `<answer>:END` to end the section. Without a `Validator` the answer becomes optional. | `"2:c4; 1-8:c23; 9:END"` |
| `Specifiable` | `<option code>=<section>.<column>`, several separated by `;`: choosing that option asks for a text stored under that section and column. | `"14=s9.c2; 7=s9.c17"` |
| `OptionStart` | Code of the first option. Default: 1. | `"0"` |
| `CheckedWhen` | For `RadioChecked`: option codes, separated by commas, for which the sub-questions apply. Default: 1. | `"2"`, `"2,3"` |
| `ShownWhen` | On a sub-question of a `RadioChecked`: the option codes, separated by commas, for which this sub-question is shown. Sub-questions with the same codes form the follow-up of those options; an option no sub-question names shows nothing. Give it to every sub-question or to none; not together with `CheckedWhen`. | `"1"`, `"2,3"` |
| `DatumIdentifier` | A JSON object as text, with a `key`, or a `section` and a `column` (single or double quotes), or just the key. | `"{'key':'country'}"`, `"{'section':'test', 'column':'hobbies'}"`, `"country"` |
| `Critical` | `"true"` marks the question as critical. | `"true"` |
| `RatingLabel` | Text beside the stars of a top-level `RatingBar` | `"Satisfaction"` |
| `Value` | Code shown by a `Data` question | `"2"` |
| `Values` | Cell values of a `GridData` part, separated by `\|` | `"2\|2"` |
| `SubLabels` | Two sub-input hint labels for `DoubleDualKBI`, separated by `\|` | `"Primary\|Secondary"` |
| `ButtonValues` | Up to 3 values written by `ButtonedKBI` buttons, separated by `\|` | `"98\|99"` |
| `Titles` | Headings for `ExpenditureKBI4x` (4) or `ExpenditureKBI8x` (3), separated by `\|` | `"Paid quantity\|Paid value\|Unpaid quantity\|Unpaid value"` |

## Validation rules (`validationRules`)

`"Validator"`: one of

`required`, `optional`, `length:N`, `email`, `greaterThan:V`, `lessThan:V`, `between:MIN:MAX`,
`match:V`, `equal:V`, `mobile`, `phone`, `landline`, `natural`, `natural:MAX`,
`natural:MIN:MAX`, `positive`.

`optional@RULE` means: the answer may be left empty, but a given answer must pass `RULE`
(for example `optional@between:1:5`). An unknown rule is an error.

## Not supported in JSON

Buttons that run an action (`ButtonInput`, `ButtonProgressInput`, `QuestionButtonGroup`, `GroupInputGridButton`) are
refused with a message (decision 2026-12-16).


Left out on purpose until the rule language is decided:

- Conditions between questions other than simple jumps (the `setConditions` pre- and
  post-conditions of Java maps), state-change and answer listeners.
- Combined validators (AND / OR).

All other input types can be written in JSON (task 001, 2026-12-16; `ButtonedKBI` stores its values, its buttons
run no action).
