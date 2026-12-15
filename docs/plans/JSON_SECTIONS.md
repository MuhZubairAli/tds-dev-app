# Plan (2026-12-16): every section of an app from one JSON file

**Status:** approved by the user 2026-12-16; tasks `docs/delegated/001`–`005`.

## Goal
Today a section is a Java class: a fragment subclass (`MemberSectionFragment`, `RosterSectionFragment`, …)
plus a map class and a label file. Forms will come from the ERP portal as JSON, so one JSON file describes
all sections of a survey (type, title, model, member eligibility, questions) and one activity shows them.
For now the sections use the existing model classes; generating the database schema from the JSON is the
next phase.

## Decisions (user, 2026-12-16)
1. One file per survey, `app/src/main/assets/survey.json`, holding all 13 demo sections.
2. Skip logic: the existing `Jumps` only (no new rule parameter; the rule engine stays postponed).
3. Member eligibility: simple fields (`ageMin`, `ageMax`, `gender`, `relation`); deleted members and members
   whose roster entry is not completed are always left out (`MemberRules`).
4. Inputs: buttons that write a value can be described (ButtonedKBI `"ButtonValues"`); buttons that run an
   action (`ButtonInput`, `QuestionButtonGroup`, `GroupInputGridButton`) stay Java only.
5. Other agents work in their own clone `../tds-dev-app-worker` (remotes = these local repos); Claude reviews,
   merges into `main` and pushes to GitHub (pushes run from Windows: `tools/push.bat`).

## File format (`survey.json`)
```json
{
  "formatVersion": 1,
  "sections": [
    {
      "id": "Trips",
      "type": "iterativeMember",
      "model": "pk.gov.pbs.tds_dev.models.MemberTrip",
      "eligibility": { "ageMin": 15 },
      "iterationLabel": "Trip {ino}: {destination}",
      "questions": [ { "questionVariables": ["destination"], "questionType": "KBI", "...": "..." } ]
    }
  ]
}
```
| Field | Meaning |
|---|---|
| `formatVersion` | `1`. Another number is refused. |
| `sections` | In order; the position is the section number (as `MetaManifestBase.registerSection` gives it). |
| `id` | Unique, the tab title and section identifier (the demo keeps today's: `Inputs`, `Roster`, `Housing`, `Health`, `Trips`, `Assets`, `Agriculture`, `Income`, `Energy`, `Water & Sanitation`, `Food Security`, `Migration`, `Remarks`). |
| `type` | `household` (one entry per household), `roster` (the household roster; exactly one section), `member` (one entry per member), `iterativeMember` (several entries per member). |
| `model` | Fully qualified class of the existing model. `household` → a `PrimaryModel`; `roster` → a `HouseholdRosterSection`; `member` → a `TertiaryModel`; `iterativeMember` → a `QuaternaryModel`. |
| `eligibility` | `member` / `iterativeMember` only, optional. `ageMin`, `ageMax` (inclusive; a member without an age fails them), `gender` and `relation` (arrays of codes). All given ones must hold. |
| `iterationLabel` | `iterativeMember` only, optional. `{ino}` and `{<model field>}` are replaced; default `"{ino}"`. |
| `questions` | Question objects as in `docs/JSON_FORM_FORMAT.md`. In statements `{:name}` is the current member's name. |

## Components
| Piece | Where | Task |
|---|---|---|
| Remaining input types in JSON; `JsonBasedQuestionnaireMap(JsonQuestion[])` | FormBuilder | 001 (worker) |
| `JsonSurvey` / `JsonSection` / `SectionType` / `EligibilityRule` / `IterationLabel`, parser + checks against the models | TDS `pk.gov.pbs.tds.survey` | 002 (Claude) |
| `survey.json` with the 13 demo sections, test that checks it | app | 003 (worker) |
| `JsonMetaManifest` (built at app start: the database needs the models), generic fragments per type, `JsonSectionsActivity` (file name + `FormContext` in the intent), dev app wiring | TDS, app | 004 (Claude) |
| T80 check of every section (done); ~~removal of the old Java maps / fragments / label files~~ cancelled: both ways stay, the demo button asks which to open | app | 005 (Claude) |

Order: 001 and 002 in parallel → 003 (needs both) and 004 in parallel → 005.
