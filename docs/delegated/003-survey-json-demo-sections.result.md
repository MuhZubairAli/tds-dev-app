# 003 survey-json-demo-sections — result
- Agent / model: Gemini (Gemini 4 Hydrogen Medium)
- Branches and last commits: app `gemini/003-survey-json` (this commit); no module repos changed
- Files changed (every one):
  - `app/src/main/assets/survey.json` (new: `formatVersion: 1`, all 13 demo sections in `MetaManifest` order)
  - `app/src/test/java/pk/gov/pbs/tds_dev/SurveyJsonTest.java` (new: checks `JsonSurvey.problems(json)` is empty and verifies section order, ids, and models against `MetaManifest`)
  - `docs/delegated/003-survey-json-demo-sections.result.md` (this file)
- Build: `.\gradlew.bat :app:assembleTrainingDebug :FormBuilder:testDebugUnitTest :TDS:testDebugUnitTest :app:testTrainingDebugUnitTest --offline --no-daemon --console=plain` → `BUILD SUCCESSFUL`
- Tests:
  - `FormBuilder`: 101 tests, 0 failures, 0 errors, 0 skipped
  - `TDS`: 65 tests, 0 failures, 0 errors, 0 skipped
  - `app`: 3 tests, 0 failures, 0 errors, 0 skipped
  - New tests:
    - `SurveyJsonTest.surveyJson_hasNoProblems`
    - `SurveyJsonTest.surveyJson_matchesMetaManifestOrderAndModels`
- Emulator checks: not applicable for this task (app wiring is task 004).

## Sections included (in `MetaManifest` order)
1. `Inputs` (`household`, `pk.gov.pbs.tds_dev.inputs.AllInputs`) — from `assets/inputs.json`
2. `Roster` (`roster`, `pk.gov.pbs.tds_dev.models.HouseholdRoster`) — from `RosterMap.java` + `assets/roster`
3. `Housing` (`household`, `pk.gov.pbs.tds_dev.models.HousingCondition`) — from `HousingConditionMap.java` + `assets/housing`
4. `Health` (`member`, `pk.gov.pbs.tds_dev.models.MemberHealth`) — from `MemberHealthMap.java` + `assets/health`
5. `Trips` (`iterativeMember`, `pk.gov.pbs.tds_dev.models.MemberTrip`, `iterationLabel: "Trip {ino}: {destination}"`) — from `assets/trips.json`
6. `Assets` (`household`, `pk.gov.pbs.tds_dev.extra.HouseholdAssets`) — from `AssetsMap.java` + `assets/household_assets`
7. `Agriculture` (`household`, `pk.gov.pbs.tds_dev.extra.Agriculture`) — from `AgricultureMap.java` + `assets/agriculture`
8. `Income` (`household`, `pk.gov.pbs.tds_dev.extra.HouseholdIncome`) — from `IncomeMap.java` + `assets/income`
9. `Energy` (`household`, `pk.gov.pbs.tds_dev.extra.Energy`) — from `EnergyMap.java` + `assets/energy`
10. `Water & Sanitation` (`household`, `pk.gov.pbs.tds_dev.extra.Sanitation`) — from `SanitationMap.java` + `assets/sanitation`
11. `Food Security` (`household`, `pk.gov.pbs.tds_dev.extra.FoodSecurity`) — from `FoodSecurityMap.java` + `assets/food_security`
12. `Migration` (`household`, `pk.gov.pbs.tds_dev.extra.Migration`) — from `MigrationMap.java` + `assets/migration`
13. `Remarks` (`household`, `pk.gov.pbs.tds_dev.extra.Remarks`) — from `RemarksMap.java` + `assets/remarks`

## Skip rules converted
- `RosterMap.java:26`: `occupation` had `.setConditions(MapConditions.askOnlyIfYes("employed"))` → added `"Jumps": "2:END"` on `employed` (`employed_2=No`, `occupation` is the last question).
- `MemberHealthMap.java:22`: `illnessType` had `.setConditions(MapConditions.askOnlyIfYes("chronicIllness"))` → added `"Jumps": "2:doctorVisits"` on `chronicIllness` (`chronicIllness_2=No`, jumps past `illnessType` to `doctorVisits`).
- `MemberHealthMap.java:28`: `hospitalNights` had `.setConditions(MapConditions.askOnlyIfYes("hospitalized"))` → added `"Jumps": "2:smokes"` on `hospitalized` (`hospitalized_2=No`, jumps past `hospitalNights` to `smokes`).

## Not expressible in JSON
- `AllInputsMap.java:122-127`: `g24` (`GroupInputGridButton`) and `buttons` (`QuestionButtonGroup` with `ButtonInput` and `ButtonProgressInput`) run Java click handlers (`AllInputsMap::showClicked`) and were omitted from `inputs.json` / `Inputs` section per decision 4.
