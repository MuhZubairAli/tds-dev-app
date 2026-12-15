# Section Fragments: Implementation Guide, Architecture Notes and Known Risks

This document records how fragment-hosted survey sections were added to the TDS framework, so the work can be repeated by hand, and lists suggested framework improvements and anticipated bugs.

**Goal:** let one activity run several survey sections (one at a time), instead of one activity per section, without breaking the existing activity-per-section flow.

**Result:**
- A new package `pk.gov.pbs.tds.section_fragments` in the TDS module holds a fragment for each section activity type.
- `SectionFragmentsActivity` in the app runs one example section of each type.

---

## Part 1 — Steps, in order

### Step 0. Understand why fragments can't simply be added

Before changing anything, check how deeply `ActivitySection` is wired into the questionnaire machinery:

```bash
grep -rlE "ActivitySection([^A-Za-z]|$)" --include=*.java module/builder/FormBuilder/src module/main/TDS/src
```

About 60 files take an `ActivitySection` parameter. That includes `QuestionnaireManager`, `NavigationToolkit`, `QuestionnaireAdapter`, `Question.initialize`, every `AskableAdapter.init` and every `Askable.bindListeners`. A `Fragment` can't extend `ActivitySection`, so these must depend on an interface instead.

To find what the interface must offer, list every method called on the context:

```bash
grep -rhoE "\b(context|mContext|getContext\(\))\s*\.\s*[a-zA-Z_]+\(" --include=*.java module/builder/FormBuilder/src/main/java \
  | sed -E 's/\s+//g; s/^[a-zA-Z()]+\.//' | sort | uniq -c | sort -rn
```

Result:
- **Android `Context` methods:** `getString`, `getLayoutInflater`, `getResources`.
- **Section methods:** `getLabelProvider`, `getUXToolkit`, `getNavigationToolkit`, `getQuestionnaireManager`, `getViewModel`, `getMap`, `getFormContainer`, `hideTopContainer`, `getErrorStatementProvider`, `restartFrom`, `getActionQuestion`, `getDefaultLabelMakerForItemSpinnerRoster`.
- **Passed as a raw `Context`:** in a few places (ArrayAdapters, a date picker dialog, theme lookups) the context itself is used as an Android `Context`.

Run the baseline build first, so later failures aren't blamed on the refactor:

```bash
./gradlew :app:assembleDebug
```

### Step 1. Add `ISectionContext` (FormBuilder submodule)

Create `module/builder/FormBuilder/src/main/java/pk/gov/pbs/formbuilder/core/ISectionContext.java`. It declares:
- `Context getAndroidContext()` — the escape hatch for APIs that need a real `Context`.
- `getLayoutInflater()`, `getResources()`, `getString(int)`, `getString(int, Object...)`, `getUXToolkit()`.
- `getQuestionnaireManager()`, `getNavigationToolkit()`, `getLabelProvider()`, `getMap()`, `getFormContainer()`, `getViewModel()`, `getErrorStatementProvider()`, `getMetaManifest()`, `getFormContext()`, `getSectionNumber()`.
- `getActionQuestion()`, `getDefaultLabelMakerForItemSpinnerRoster()`, `restartFrom(String)`, `showTopContainer()`, `hideTopContainer()`.

Why these signatures work:
- `Activity` and `Fragment` already have public methods with exactly these signatures for `getString`, `getResources` and `getLayoutInflater`. In `Fragment` they are `final`, which is allowed because an inherited public method can satisfy an interface method.
- `getAndroidContext` is deliberately not named `getContext`, because that would clash with `Fragment.getContext()`.

### Step 2. Make `ActivitySection` implement it

In `ActivitySection.java`:
1. Change the class declaration to `public abstract class ActivitySection extends ThemedCustomActivity implements ISectionContext`.
2. Add `import android.content.Context;`.
3. Add this method:
   ```java
   @Override
   public Context getAndroidContext() { return this; }
   ```

Every other method already exists on the class as `public`.

### Step 3. Replace the parameter types (mechanical)

Run this in Git Bash from the `module` folder. It skips the `ActivitySection*` classes themselves:

```bash
files=$(grep -rlE "ActivitySection([^A-Za-z]|$)" --include=*.java builder/FormBuilder/src main/TDS/src | grep -v "/core/ActivitySection")
for f in $files; do
  sed -i -E 's/import pk\.gov\.pbs\.formbuilder\.core\.ActivitySection;/import pk.gov.pbs.formbuilder.core.ISectionContext;/;
             s/\bActivitySection(\s+(context|mContext)\b)/ISectionContext\1/g;
             s/\bActivitySection(\s+getContext\s*\()/ISectionContext\1/g' "$f"
done
```

This touches 53 files, including `IQuestionnaireManager.getContext()`, `QuestionnaireManager`, `NavigationToolkit`, `QuestionnaireAdapter`, `JsonBasedQuestionnaireMap`, `Question`, `QuestionHeader`, all input adapters and inputs, and TDS's `DefaultQuestionnaireManager` constructor.

### Step 4. Fix the places that need a real Android `Context`

Compile to find them:

```bash
./gradlew :FormBuilder:compileDebugJavaWithJavac
```

Then replace `context` with `context.getAndroidContext()` at each place listed below (all under `formbuilder/inputs/`; line numbers are from the time of the change):

| File | Line | Use |
|---|---|---|
| `singular/SpecifiableSelectable.java` | 137 | `new ArrayAdapter<>(...)` |
| `singular/DateInput.java` | 229 | `new DatePickerDialog(...)` |
| `grouped/GroupInputAnnex.java` | 214 | `new ArrayAdapter<>(...)` (multi-line) |
| `singular/AutoCompleteKeyboardInput.java` | 223 | `new ArrayAdapter<>(...)` (multi-line) |
| `grouped/checked/subgroups/SGExpenditureKBI4x.java` | 263–264 | `ThemeUtils.getColorByTheme(...)` |
| `grouped/checked/subgroups/SGExpenditureKBI8x.java` | 271–272 | `ThemeUtils.getColorByTheme(...)` |
| `grouped/grid/GroupInputGridKBI.java` | 154–155 | `ThemeUtils.getColorByTheme(...)` |
| `singular/SpinnerInput.java` | 92 | `new ArrayAdapter<>(...)` |
| `singular/AnnexInput.java` | 165 | `new ArrayAdapter<>(...)` (multi-line) |
| `singular/HouseholdMembersSpinnerInput.java` | 203 | `new ArrayAdapter<>(...)` |

### Step 5. Remove casts that assume the view's context is the section

The compiler won't catch these. With fragments, `view.getContext()` returns the host activity, not the section.

1. **`GroupInputAdapter`** (`inputs/abstracts/adapters/GroupInputAdapter.java`)
   - **Before:** `unlockAskables()` did `((ActivitySection) getAskables()[0].getView().getContext()).getQuestionnaireManager()`. With fragments that is a `ClassCastException`.
   - **Fix:** in `init(...)`, right after `super.init(...)`, store the manager:
     ```java
     if (mQuestionnaireManager == null) mQuestionnaireManager = context.getQuestionnaireManager();
     ```
     Then in `unlockAskables()` remove the cast and add `&& mQuestionnaireManager != null` to the condition.
2. **`AutoCompleteKeyboardInput.requestFocus()`**
   - **Before:** cast `(ThemedCustomActivity) getView().getContext()`.
   - **Fix:** cast to `pk.gov.pbs.utils.CustomActivity` instead, which is all that's needed for `getUXToolkit()`. This works for any `CustomActivity` host.

To check for more casts like these:

```bash
grep -rnE "\(\((ActivitySection|CustomActivity|ThemedCustomActivity)\)" --include=*.java module/
```

Compile FormBuilder and TDS. Both should pass with no other changes:

```bash
./gradlew :FormBuilder:compileDebugJavaWithJavac :TDS:compileDebugJavaWithJavac
```

### Step 6. Create the fragment classes (TDS submodule)

Create these files in `module/main/TDS/src/main/java/pk/gov/pbs/tds/section_fragments/`.

**`ISectionFragmentHost`** — implemented by the host activity:
- `onNavigateToSection(int sectionNumber, FormContext fc)`
- `onExitSections()`

**`SectionFragment`** — a port of `ActivitySection`, implementing `ISectionContext`. It differs from the activity in these ways:

| Concern | Activity (`ActivitySection`) | Fragment (`SectionFragment`) |
|---|---|---|
| Setup | `onCreate` + `onPostCreate` | `onViewCreated` runs, in order: `initSection(view)`, the hook `onSectionInitialized()` (replaces code that subclasses ran after `super.onCreate`), `setupToolboxUI(view)`, `determineCourseOfAction()` |
| Input form context / resume model | Intent extras | Fragment arguments, under the same keys (`Constants.Index.INTENT_EXTRA_*`); factory `SectionFragment.newInstance(Class, FormContext)` |
| `UXToolkit` | Its own | The host's: `((CustomActivity) context).getUXToolkit()` in `onAttach` |
| Section navigation | `startActivity` + `finish` | `navigateToSection(n)` updates and persists the FormContext, then calls `host.onNavigateToSection(n, fc.cloneWithSection(n))`. `requestNavigateToSection(n)` is public so the host can trigger a save first, then navigate |
| Force exit | Starts the starter activity | `host.onExitSections()` |
| Toolbox | Toolbox layouts inflated at runtime into `container_toolbox` | Toolbox included statically in each fragment layout. Only the assignment header is inflated, at index 0 |
| Data display tabs | `getSupportFragmentManager()` | `getChildFragmentManager()` + `getViewLifecycleOwner().getLifecycle()` |
| Back press | `onBackPressed()` override | An `OnBackPressedCallback` tied to the view lifecycle. Same behavior as the activity: back closes the data panel or collapses the toolbar, and never leaves the section |
| Global crash handler | Installs one that calls `System.exit(0)` | **Not copied** (the audit flags it as a defect) |
| ViewModel | Activity-scoped | Fragment-scoped. The filtered member list is reset on every `initSection`, so a recreated view doesn't duplicate members |
| Save helpers | `safeSaveOrUpdateModel(Runnable)` and `(RunnableWithReult)` | Same, unified around one `RunnableWithResult` implementation |

**Type-specific fragments** — each one ports the framework class and the TDS class it corresponds to:

| Fragment | Ports | Layout | Toolbox controls |
|---|---|---|---|
| `HouseholdSectionFragment` | `ActivitySectionHousehold` + `HouseholdActivity` | `fragment_section_household` | `spi_1` (sections) |
| `MemberSectionFragment` | `ActivitySectionMember` + `MemberActivity` | `fragment_section_member` | `spi_1`, `spi_2` (members) |
| `IterativeMemberSectionFragment` | `ActivitySectionMemberIterative` + `IterativeMemberActivity` | `fragment_section_iterative_member` | `spi_1`, `spi_2`, `spi_3` (iterations) |
| `RosterSectionFragment` | `RosterActivity` | `fragment_section_roster` | `spi` (members), `btn` (long-press to delete a member) |

Things to watch while porting:
- **`getQuestionBuilder()`** is package-private in `pk.gov.pbs.formbuilder.core`. Use the public `mMap.setModel(null)` instead; it does the same thing.
- **Adapters and spinners:** use `requireContext()` instead of `this` or `getApplicationContext()`. The themed context is needed for the `?attr/...` lookups.
- **Repeated store logic:** added the hook `onSectionModelStored(PrimaryModel)` so member sections can refresh their spinners without copying the save/update methods.
- **Member filtering:** `filterHouseholdMembers()` is overridable. Member sections use `MemberEligibilityCriteria`; the roster uses `status == 1`.
- **Roster delete:** derives identifier columns per model with `FormContextUtil.get*IdentifierColumn(model)`. The original hard-coded `pcode`, which doesn't exist in this app's models. It iterates over the models of `CustomApplicationBase.getMetaManifest()`, so every table is covered.
- **Integer comparisons:** the originals compare `Integer == Integer` in places, which compares references and fails above 127. The ported code uses `.intValue()` where both sides are boxed.

### Step 7. Create the fragment layouts (TDS submodule)

Create these in `module/main/TDS/src/main/res/layout/`:

| File | Content |
|---|---|
| `include_section_form_body.xml` | The `FrameLayout` with `rvSurveyForm` and `container_data_display` (`tab_layout`, `view_pager`), copied from `activity_section_survey.xml`. `app:layout_behavior` is on the root, and the `<include>` doesn't set width or height, so the include keeps the root's behavior. |
| `toolbox_fragment_section_action_buttons.xml` | `container_section_actions` with `action_back`, `action_next`, `action_toggle_data`, `action_force_exit`. The labels are "Previous Section / Next Section / View Data / Exit". |
| `fragment_section_household.xml` | `CoordinatorLayout` → `AppBarLayout` (`container_top_appbar`) → `Toolbar` → `container_toolbox`, which includes `toolbox_form_household_section_filter_spi` and the action buttons; then `pb_form`; then the form body include. |
| `fragment_section_member.xml` | Same, with `toolbox_form_member_section_filter_spi_2x`. |
| `fragment_section_iterative_member.xml` | Same, with `toolbox_form_iterative_member_section_filter_spi_3x`. |
| `fragment_section_roster.xml` | Same, with `toolbox_form_roster_section_filter_spi_btn`. |

View IDs must match the FormBuilder IDs: `rvSurveyForm`, `pb_form`, `container_top_appbar`, `container_toolbox`, `container_data_display`, `tab_layout`, `view_pager`, `container_section_actions`, `action_*`, `spi*`, `btn`. Java code references them through `pk.gov.pbs.formbuilder.R`. Layouts are referenced through `pk.gov.pbs.tds.R.layout.*`.

Compile TDS:

```bash
./gradlew :TDS:compileDebugJavaWithJavac
```

### Step 8. App: models, maps, labels

**Models** (`app/.../models/`):

| Model | Base class | Fields |
|---|---|---|
| `HousingCondition` | `SecondaryModel` | `dwellingType`, `rooms`, `drinkingWater`, `facility1..4` |
| `MemberHealth` | `TertiaryModel` | `healthStatus`, `chronicIllness`, `illnessType`, `doctorVisits` |
| `MemberTrip` | `QuaternaryModel` | `destination`, `purpose`, `transport`, `nights` |

Each model also has its identifier fields and getters/setters, the same as the existing models.

**Maps** (`app/.../maps/`):
- `HousingConditionMap`
- `MemberHealthMap` — `illnessType` has a `Question.Conditions` whose `PreCondition` returns `SKIP` unless `manager.getAnswerFrom("chronicIllness")[0][0].toInt() == 1`. `SKIP` is the empty string, and `QuestionnaireManager.advanceQuestion()` skips the question when it sees it.
- `MemberTripMap`

Use `NaturalNumberValidator(min, max)` for numeric questions.

**Labels** (`app/src/main/assets/`): files `housing`, `health` and `trips`. Radio options are keyed `key_<n>`, checkbox options `key<n>`, and the `{:name}` placeholder is filled in by `specifyLabelPlaceholders()`.

The roster section reuses the existing `Roster` model, `RosterMap` and `roster` labels. That way both flows share household members, and the `Roster` table schema stays the same.

### Step 9. App: concrete fragments and their manifest

1. **Concrete fragments** (`app/.../section_fragments/`):
   - `RosterFragment` extends `RosterSectionFragment`
   - `HousingConditionFragment` extends `HouseholdSectionFragment`
   - `MemberHealthFragment` extends `MemberSectionFragment`
   - `MemberTripsFragment` extends `IterativeMemberSectionFragment`

   Each one implements the same methods as the corresponding activity, except that the label provider uses `new LabelProvider(requireContext(), "<asset>")`. Each one also overrides `constructMetaManifest()` to return `FragmentSectionsManifest.getInstance()`.
2. **`FragmentSectionsManifest`** (extends `MetaManifestBase`):
   - `SECTIONS` = the four fragment classes.
   - `MODELS` = `Roster`, `HousingCondition`, `MemberHealth`, `MemberTrip`. `MODELS[i]` must be the model of `SECTIONS[i]`.
   - Plus the section identifiers.
3. **`MetaManifest.MODELS`:** add `HousingCondition`, `MemberHealth` and `MemberTrip` after the framework models. Database tables are created only from the application manifest that `CustomApplication` returns. Without this step the tables don't exist.

Why there is a separate manifest:
- The section number is the class's index in `getSections()`, and `MODELS[i]` must match `SECTIONS[i]`.
- Putting the fragments in `MetaManifest` would list `Roster` twice in `MODELS`.
- It would also let an activity's "next section" try to `startActivity` a fragment class.

### Step 10. App: host activity, entry point, manifest

1. **Layout** `app/src/main/res/layout/activity_section_fragments.xml`: a `TabLayout` (`tab_sections`, one tab per section) above a `FrameLayout` (`container_section`).
2. **`SectionFragmentsActivity`** extends `ThemedCustomActivity` and implements `ISectionFragmentHost`:
   - Shows a section with `replace(container, SectionFragment.newInstance(cls, fc), TAG)`.
   - Tapping a tab calls `current.requestNavigateToSection(pos)`, which saves first. The previous tab stays selected until the fragment actually navigates. A `mSyncingTabs` flag stops programmatic tab selection from triggering navigation again.
   - `onExitSections()` calls `finish()`.
   - Saves the current section number in `onSaveInstanceState`.
3. **`StarterActivity`:** "Start Survey" now shows a chooser with two options: "Activity per section" (household 11) and "All sections in single activity" (household 12). It is launched from the main menu because `MainMenuActivity` is what guarantees a login session, and `DefaultQuestionnaireManager` reads `getLoginPayload().getUserName()`.
4. **`AndroidManifest.xml`:** add `<activity android:name=".activities.SectionFragmentsActivity" android:exported="false" />`.

Build:

```bash
./gradlew :app:assembleDebug
```

### Step 11. Verify on a device or emulator

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n pk.gov.pbs.tds_example/.activities.StarterActivity
```

Test sequence:
1. Start Survey → "All sections in single activity".
2. Add a roster member, then press **Go to Next Section**.
3. Fill in Housing and press **Next**.
4. In Member Health, answer **No** to chronic illness. The illness-type question must be skipped.
5. In Member Trips, add two iterations for one member.

Check the stored data:

```bash
# Git Bash: prevent /sdcard and other paths from being rewritten
export MSYS_NO_PATHCONV=1
adb shell run-as pk.gov.pbs.tds_example ls databases
adb shell "run-as pk.gov.pbs.tds_example sqlite3 databases/<name>.db \"SELECT * FROM MemberTrip WHERE hhno=12\""
```

Environment pitfalls found during testing:
- **Startup crash:** `adb install -g` grants `READ_PHONE_STATE`. `SyncScheduler.notifyVersionUpdate` then calls `getDeviceId()`, which throws `SecurityException` on Android 10+. With the local `DEBUG_MODE = true` in utils, `ExceptionReporter` rethrows it and the app crashes at startup. Workaround: `adb shell pm revoke pk.gov.pbs.tds_example android.permission.READ_PHONE_STATE`, or install without `-g`.
- **Screenshots:** `adb exec-out screencap -p > file` corrupts the PNG in Git Bash. Use `adb shell screencap -p /sdcard/s.png && adb pull /sdcard/s.png`.
- **Emulator lifetime:** start the emulator with PowerShell `Start-Process`. When it's launched as a background job of a shell, it dies with that shell.
- **Not verified:** jumping sections by tapping the host's tabs. Navigation with the in-form buttons was verified. Retest the tab path by hand.

### Step 12. Commit order

1. Commit inside `module/builder` (FormBuilder interface and refactor).
2. Commit inside `module/main` (on branch `skeleton`): the `section_fragments` package and layouts.
3. Commit in the root repo: the app changes plus the updated submodule pointers.

---

## Part 2 — Architectural suggestions

1. **Move section logic out of the host classes.**
   - **Problem:** the section logic now exists twice: in the `ActivitySection*` classes plus the TDS activities, and in the `*SectionFragment` classes. Every fix has to be made in both places, and they will drift apart.
   - **Suggestion:** a plain `SectionController` hierarchy (household, member, iterative, roster) that owns the map, manager, view model, navigation and save logic, and talks to a small `SectionHost` interface (views, dialogs, navigate, exit). Activities and fragments would then be thin adapters of about 50 lines each, and the controller becomes testable without Android.

2. **Describe sections explicitly instead of by array position.**
   - **Problem:** today the section number is the class's index in `getSections()`, the model is matched by the same index in `getModels()`, and the label asset name is a string hard-coded in each class. This is fragile (arrays can be misaligned), the same class can't appear twice, and table creation is mixed up with section definition.
   - **Suggestion:** a `SectionDescriptor(id, title, hostClass, modelClass, labelsAsset, mapFactory)` list, kept separate from a "models for schema" list.

3. **Scope the FormContext to a flow.**
   - **Problem:** the `FormContext` table is keyed by `PI/SI/SeNo`. Two manifests that use the same section numbers for the same household would overwrite each other's resume points. That's why the demo uses a separate household.
   - **Suggestion:** add a flow or manifest ID to `FormContext`.

4. **Split `ISectionContext` into smaller interfaces.**
   - **Problem:** inputs only need inflater, labels, UX and navigation, but receive everything.
   - **Suggestion:** split into `ViewEnvironment` (context, inflater, resources, UX), `QuestionnaireAccess` (manager, map, labels, error statements) and `SectionNavigation` (restart, action question, top container). This also matches the TODO comments already in `QuestionnaireManager`.

5. **Inject dependencies instead of using static singletons.** `CustomApplicationBase.getMetaManifest()`, `ErrorStatements.getInstance()`, the static `QuestionnaireManager.mOnAnswerTasks` and the static `QuestionnaireAdapter.FORCE_ASK_NEXT` make sections share state, and that matters more now that several sections live in one process and one activity. Pass them through constructors or a per-section scope.

6. **Use real database migrations.**
   - **Problem:** the DB version is the sum of table versions, and `onUpgrade` drops all tables. Adding the three demo tables wipes data on existing installs.
   - **Suggestion:** use versioned migrations that run `CREATE TABLE IF NOT EXISTS` for new models and `ALTER TABLE` for changed models.

7. **Make fragments safe to recreate.**
   - `FragmentDataDisplay` takes constructor arguments, so Android can't recreate it after process death. Pass the section number in arguments and get the view model from the parent fragment with `ViewModelProvider(requireParentFragment())`.
   - The section fragment should save its live `FormContext` (current member and iteration) to `onSaveInstanceState` and prefer it over the original arguments.

8. **Replace `AsyncTask`.** It is deprecated, and `OnAnswerHandlerExecutor` is cached in a static map keyed only by question index (see bug 1). Use an `Executor` or coroutines, and cancel the work with the section's lifecycle.

9. **Make error handling safe in production.** Decouple `ExceptionReporter`'s rethrow from `DEBUG_MODE`, or use a separate `STRICT_MODE`. Never call `getDeviceId()` on API 29+.

---

## Part 3 — Anticipated bugs and issues

Severity: **H** = can crash or lose data; **M** = wrong behavior in plausible flows; **L** = edge case or maintainability.

| # | Sev | Where | Issue | Suggested fix |
|---|---|---|---|---|
| 1 | H | `QuestionnaireManager.executeInNewThread` (existing code) | The executor cache is a **static** map keyed by question index. A second `execute()` of a finished `AsyncTask` throws `IllegalStateException`. Across sections (or after a repeat), a matching index also reuses the stale `Question` and handler. Nothing in the app calls it today, so it's latent. | Create a new executor per call, or key by manager + index and drop finished tasks. |
| 2 | H | Fragment recreation (rotation, process death) | `FragmentDataDisplay` can't be recreated by `FragmentManager` (no no-arg constructor), which crashes the restore. The same problem exists in activities. | Give it a no-arg constructor plus arguments (suggestion 7). |
| 3 | M | `SectionFragment.initSection` on recreation | It re-reads the **original** `FormContext` from the arguments, so the current member or iteration chosen later is lost and the section restarts from the first eligible member. | Save the live FormContext in `onSaveInstanceState`. |
| 4 | M | Posted callbacks after the fragment is replaced | `NavigationToolkit` handler posts, `changeCurrentMember`'s `post(askNextQuestion)`, spinner listeners and `UXToolkit` dialog callbacks can run after the fragment is detached. `requireContext()` then throws, or the code writes to a dead section. Only `startSectionImmediate` and `resumeSection` check `isAdded()`. | Check `isAdded()` / `getView() != null` in those callbacks, or route posts through `getViewLifecycleOwner()`. |
| 5 | M | Host tab navigation | Tapping tabs quickly can stack several "Lock all questions" confirmation dialogs, each of which navigates. Tab-tap navigation was **not verified** on a device. | Ignore taps while a navigation is pending, and test this path by hand. |
| 6 | M | Two manifests in one database | Activity and fragment flows on the **same household** overwrite each other's `FormContext` rows, because section numbers 0–3 mean different sections. Main-menu resume could then open the wrong activity. Mitigated by using household 12. | Suggestion 3. |
| 7 | M | `ViewModelSection.init` (existing code) | `mHouseholdMembers` and `mSectionEntries` are cached once and only reloaded when the matching flag is true. Activities also re-add filtered members on rotation, which duplicates them. Fragments reset the filtered list, but activities still have the bug. | Reset all three caches in `init`. |
| 8 | M | `nseCurrentMemberId(SP_MEMBERS_LAST_VALUE)` (copied from existing code) | It compares a **spinner position** with a **member ID**. It only works when positions and IDs happen to line up. | Store the last selected member ID instead of the position. |
| 9 | M | Existing roster/member code | `Integer == Integer` comparisons (for example `getTertiaryIdentifier() == ms.getTertiaryIdentifier()` in `ActivitySectionMember`) are false for values above 127. Fixed in the fragments, still present in the activities. | Use `Objects.equals` or `.intValue()`. |
| 10 | M | `RosterSectionFragment.deleteMember` | It marks rows `status=0` in **every** application model with PI/SI/TI columns, not only this flow's. For the head member it only blocks deletion when other members exist. There is no transaction, so a failure part-way leaves some tables updated. | Wrap the updates in a transaction. |
| 11 | M | Startup (existing code) | `getDeviceId()` + `DEBUG_MODE` rethrow crashes the app on Android 10+ whenever `READ_PHONE_STATE` is granted. | Suggestion 9. |
| 12 | L | `SectionFragment` back press | Back is always consumed (same as the activities), so users can only leave through **Exit**. This may surprise testers. | Make it configurable; for example, after a second back press call `onExitSections()`. |
| 13 | L | `LabelProvider` constructor | Calls `Locale.setDefault(...)`, a process-wide side effect. With several sections in one activity, the last-built section's locale wins. | Pass the locale explicitly instead of setting the default. |
| 14 | L | Static `QuestionnaireAdapter.FORCE_ASK_NEXT` | The counter for "forced entry" taps is shared across all sections and adapters. | Make it an instance field. |
| 15 | L | API compatibility | Changing `ActivitySection` parameters to `ISectionContext` breaks any other app that overrides `bindListeners(ActivitySection, …)`, `init(ActivitySection, …)` or `IQuestionnaireManager.getContext()`. | Note it in the framework changelog and bump the version. |
| 16 | L | `MemberSectionFragment.refreshTopContainerSpinner` | Rebuilds the adapter and sets a new item listener each time. The spinner keeps its old selection index, which can fire `onItemSelected` and trigger an extra save. Inherited from the activities. | Update the adapter's data in place. |
| 17 | L | Theme | Section layouts depend on `?attr/...` values from the theme `ThemedCustomActivity` applies. A host that extends a plain `CustomActivity` without that theme will crash or render wrongly. | Check the theme in `onAttach`, or document it as a requirement of the host. |
