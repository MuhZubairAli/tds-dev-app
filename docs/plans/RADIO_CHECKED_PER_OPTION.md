# Plan (pinned 2026-12-01): GroupInputRadioChecked with sub-inputs per option

**Status:** implemented 2026-12-01 (committed 2026-12-15); JSON `ShownWhen` added 2026-12-15 (DECISIONS) (see DECISIONS 2026-12-01 "RadioChecked: sub-inputs per option"); open decisions taken as recommended. Kept for reference.

Earlier status: pinned, not started. Discussed 2026-12-01; decisions below still open. Re-check against
the "answers as a tree" plan (`ANSWER_TREE.md`) before starting: that plan may replace the
answers-array part of this one.

## Goal

1. Each option of a RadioChecked can have its own sub-inputs (one or more), or none.
2. Unit tests.
3. The answers array matches the question structure.

## Today (FormBuilder, `inputs/grouped/checked/GroupInputRadioChecked.java`)

- One `GroupInputRBI`, one flat `mSubInputs`, an optional `GroupInputCheckedPredicate` (`checkedWhen`);
  without it the sub-inputs show for code 1.
- `mAnswers` = radio part only (code, optional specify text); `getAnswers()` concatenates
  radio + all sub-inputs at fixed offsets.
- Defects: `getAnswer(int)` / `setAnswer(int)` use `mSubInputs[i - 1]` (wrong input / out of bounds);
  `setAnswers` and `getAnswer` size sub-inputs with `gi.getAnswers().length` (null for an unanswered
  radio, differs from `getAnswersLength()`); the "show sub-inputs" predicate is written five times
  and the copies disagree; `importAnswer` restores all sub-inputs whatever the stored code;
  `exportAnswer` swallows sub-input errors; `mSubInputs[0].requestFocus()` without a length check.

## Design

1. **Branches.** `RadioCheckedBranch` (package-private): option codes (or legacy predicate), its
   sub-inputs, its offset in the answers array. One branch may serve several codes.
2. **Fixed answers layout:** `[code | specify text if any option is specifiable | branch 1 inputs |
   branch 2 inputs | ...]`. Length = radio part + all inputs of all branches (nested via
   `getAnswersLength()`). Unselected branches keep their positions, reported as null. Offsets computed
   once in the constructor.
3. **Behaviour:** validate / hasAnswer / export use the radio + selected branch; import restores the
   branch of the stored code; one container per branch inside `container_input_group`, inflated on
   first selection; `getSubInputs()` returns all branches (DUS `GridAnswers`), plus
   `getSubInputs(code)` / `getSelectedSubInputs()`; `isComplete()` = selected option has sub-inputs.
4. **Builder:** `.option(code, inputs...)`, `.option(int[] codes, inputs...)`; `prepare()` refuses
   unknown codes, a code in two branches, duplicate sub-input indexes, mixing with `add`/`checkedWhen`.
5. **Tests (plain JUnit):** length incl. specifiable and nested; offsets; plain option; validation of
   selected branch only; `setAnswers` round trip and `getAnswer(i)`/`setAnswer(i)` for all positions;
   legacy `checkedWhen`; export/import with a test model; `hasIndex` / `getSubInputs`; builder checks.
   Needs `testOptions.unitTests.returnDefaultValues = true` (or no `Log` in tested paths).
6. **Then:** `GroupInputRBI` auto-next logic, demo G18, DECISIONS, ROADMAP, one commit.

## Open decisions (recommendation first)

1. Builder style: `option(code, inputs...)` / nested `.option(1).add(..)`.
2. Switching option: keep typed values hidden (not reported) / clear at once.
3. Old values in a saved entry after a change (audit 10.7): separate change / now.
4. JSON: keep `CheckedWhen`, per-option later / add `ShownWhen` now.
5. Legacy `checkedWhen`: deprecate / migrate. (2026-12-01: the user said past projects can be ignored
   — framework is updated for future projects, so compatibility is no longer a constraint.)
