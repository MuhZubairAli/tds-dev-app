# TDS Coding Style & Conventions

This is the style guide for all new and changed code in the TDS modules. It starts from **how the code is already written** (taken from the current six submodules, ~300 Java files, Nov 2026) and fixes the habits that cause bugs or make the code hard to read.

**Rule of use:** new code follows this file completely. When editing existing code, follow it in the lines you touch. Don't reformat whole files you aren't otherwise changing, because that makes diffs unreadable.

---

## 1. Conventions you already use (keep them)

| Area | Your convention | Notes |
|---|---|---|
| Indentation | 4 spaces, no tabs | Consistent across all 295 files. |
| Braces | Opening brace on the same line (K&R) | 100% consistent. |
| Member fields | `m` prefix for non-public instance fields (`mContext`, `mValidator`, `mRepository`) | Used ~240 times. Keep it, but apply it **everywhere** (see §2.9). |
| Interfaces | `I` prefix (`IValidator`, `IMetaManifest`, `IQuestionnaireManager`) | Dominant style. Keep it for new interfaces. Callback interfaces may use `On…Listener` / `…Callback` names. |
| Annotations | `@Override` always, `@NonNull` / `@Nullable` on many parameters | Good habit; extend it to all public method parameters and return values. |
| Lambdas | Used widely (~500) instead of anonymous classes | Keep. |
| Packages | `pk.gov.pbs.<module>.<layer>`: `core`, `models`, `models.pojos`, `database.dao`, `exceptions`, `validator`, `inputs.*`, `utils` | Keep this layering. |
| Extension design | Abstract base classes + small interfaces that apps implement (`ActivitySection`, `IMetaManifest`, `IErrorStatementProvider`) | A good framework design, so keep it. |
| Javadoc | On core classes, describing intent and naming rules (e.g. `ModelBasedDatabaseHelper`) | Keep. Write it in plain Javadoc; heavy `<u><b>` HTML is hard to read in source. |
| Context safety | `WeakReference<Activity>` in long-lived helpers (`UXToolkit`) | Keep. |

---

## 2. Habits to change (with the better way)

Each item gives the count found in the code, why it is a problem, and what to do instead.

### 2.1 Exceptions are swallowed or rethrown blindly. *Most important.*
- `ExceptionReporter.handle(e)` is used in **127** catch blocks as a "make it go away" idiom. There are **87** `catch (Exception …)` / `catch (Throwable …)` blocks, and variables are named `ignored` / `ignore` **35** times.
- Why it's bad: a failed save of survey data looks the same as success. This is the root cause of several critical audit findings (§2.2, §3.4).
- **Do instead:**
  - Catch the **specific** exception you expect, at the level that can actually handle it.
  - Can't handle it? Let it propagate, or wrap it in a meaningful checked/unchecked exception with context: `throw new DataSaveException("Saving section " + section, e);`
  - Never leave a catch block empty. If ignoring is truly correct, write a comment that says why.
  - Log through one logger abstraction (`TdsLog`), never `printStackTrace()` or `System.out`.

### 2.2 Generic `RuntimeException` for argument errors
- Example: `throw new RuntimeException("Either min or max must be set")`.
- **Do instead:** `IllegalArgumentException` for bad arguments, `IllegalStateException` for wrong state, and custom exceptions (ending in `Exception`) for domain errors. Rename `UnsupportedDataType` → `UnsupportedDataTypeException`.

### 2.3 Telescoping constructors and duplicated constructor code
- `KeyboardInput` has **10** constructors. `BetweenValidator` repeats the same null-check in 4 constructors.
- **Do instead:**
  - Chain constructors to **one** main constructor that holds all validation and assignment.
  - When a class has more than ~3 optional settings, use a **Builder**: a static `builder(required...)` method, one method per option, `build()` at the end: `KeyboardInput.builder("q1").inputType(NUMBER).validator(v).filters(f).build();`. Required values go into `builder(...)`, never into an option method.
  - In questionnaire maps use the fluent builders of `QuestionnaireBuilder` (`builder.rbi("c3").columnCount(ColumnCount.DOUBLE).required().insert();`), not the deprecated `make...` / `prepareGI_...` methods. Examples: `assets/lfs_maps/new*.java`, `assets/hbs_maps/new*.java`.
  - JSON-driven forms will create inputs from config anyway (Factory, see §3).

### 2.4 Static mutable state
- **52** `static` non-final fields (e.g. `StaticUtils.handler`, static dialog in `DateInput`, global navigation flags).
- Why it's bad: memory leaks, state leaking between surveys and households, and code that can't be tested (audit §3.9, §5.9, §5.10).
- **Do instead:** pass state in through constructors (dependency injection), or keep it in a `ViewModel` / repository. `static` is only for `final` constants and pure stateless helper methods.

### 2.5 Blocking "async" calls (sync-over-async)
- DAOs submit work to an executor and then immediately block on `DatabaseUtils.getFutureValue(future)`. That is slower than a plain direct call, and it still blocks the calling thread (often the UI thread → ANR).
- **Do instead:** choose one approach on purpose:
  - DAO/repository methods are **synchronous** and documented `@WorkerThread`. The caller runs them on a background executor and posts the result back (callback or `LiveData`).
  - Background or retryable work (sync, upload, backup) goes through **WorkManager**.
  - Never call a DB or network method from the main thread.

### 2.6 Sentinel return values and nulls instead of results
- Example: `return (long) Constants.INVALID_NUMBER;` to signal "no login payload". `Integer status; // 1=active, 2=complete, null|0= pending`.
- **Do instead:**
  - Return `null` only when it's annotated `@Nullable`. Otherwise throw, or return a small result object.
  - Replace magic codes with constants in one place or an `enum` with a `code` field (`AssignmentStatus.ACTIVE(1)`), and keep the `Integer` column only for storage.

### 2.7 Commented-out code
- About **310** lines of code that are commented out (e.g. `//hideSystemControls();`).
- **Do instead:** delete it, because git keeps history. If something is intentionally disabled, leave a single comment that says why, plus a TODO with a ticket or audit reference.

### 2.8 God classes and grab-bag utils
- `QuestionnaireMap` (1715 lines), `ModelBasedDatabaseHelper` (1152), `ActivitySection` (977), `FileManager` (871), `CustomActivity` (793). Also catch-all classes like `StaticUtils`, `UXToolkit`, `SystemUtils`.
- **Do instead:**
  - Aim for one responsibility per class. A class over ~400 lines or with more than ~25 public methods is a signal to split it.
  - Name helpers after what they do (`DialogHelper`, `PermissionHelper`, `SqlBuilder`), not "Static" or "Toolkit".
  - Split large classes only when a task touches them, and only with tests in place.

### 2.9 Inconsistent field naming and visibility
- Fields with no access modifier in activities (`RequestQueue webRequestQueue; Button btnScanOnline, …;`). Non-prefixed protected fields (`inputElement`, `inputType`) sit next to `m`-prefixed ones in the same class. Several fields are declared on one line.
- **Do instead:**
  - Every field gets an explicit modifier, `private` by default.
  - Non-public instance fields get the `m` prefix. Views follow the same rule (`mBtnScanOnline`).
  - Declare one field per line.

### 2.10 Model classes: public fields, snake_case, dummy data
- `BlockAssignment` mixes camelCase (`regionCode`) and snake_case (`assignment_date`) public fields and holds `getDummy()` test data in production code.
- **Do instead:**
  - Java field names are camelCase. If a server/DB name differs, map it with an annotation (`@SerializedName("assignment_date")` / a column-name annotation in DatabaseSchemaGenerator).
  - Public fields are acceptable **only** for plain DB/JSON models (and they must be documented as such). Any class with behavior uses private fields and getters.
  - Dummy/sample data goes in `src/debug` or `src/test`, never `src/main`.
  - Store dates as ISO-8601 strings or epoch millis consistently, through `DateTimeUtil`.

### 2.11 Braceless multi-line `if`
- About **1280** `if (…)` lines with the statement on the next line and no braces.
- Why it's bad: adding a second line later silently puts it outside the `if`.
- **Do instead:** always use braces. The only exception is a guard clause on the **same line**: `if (x == null) return;`.

### 2.12 Mixed `){` and `) {`
- About 2000 vs 3500 occurrences.
- **Do instead:** use `) {` with one space. The same goes for `if (`, `for (`, `catch (`, and spaces around operators.

### 2.13 Hard-coded UI text
- **52** string literals in `setText` / `Toast`, plus literal alert messages (`"Invalid Form Context… contact DPC@PBS"`). Only 53 uses of `getString(R.string…)`.
- **Do instead:**
  - All user-facing text goes in `res/values/strings.xml`. This is required for Urdu/regional translations.
  - Never show stack traces or server errors to users. Show a friendly message and log the details.
  - Validator messages go in resources too, using format args (`%1$s`).

### 2.14 `findViewById` everywhere
- **421** `findViewById` calls vs 4 uses of ViewBinding.
- **Do instead:** use ViewBinding in all new and modified layouts. Convert old screens only when you are working on them.

### 2.15 Naming oddities
- Class names: `AP_Backup`, `S1Model`, `s6QtyInputFilter`.
- Constants: `Notification_Channel_ID`, `CrossRed`.
- Method names: `MD5()`, `ExecPreCondition()`.
- **Do instead:**
  - Classes use `UpperCamelCase` with no underscores. Survey-specific names should still read clearly (`Section1Model` or a descriptive name).
  - Methods and fields use `lowerCamelCase`.
  - Constants use `UPPER_SNAKE_CASE`.
  - Acronyms are written as words: `md5()`, `ApBackup`, `HttpClient`.

### 2.16 Imports, line length, typos
- Imports aren't grouped. 348 lines are over 140 characters. There are typos in comments and commits (`cousrse`, `seperated`).
- **Do instead:**
  - Let Android Studio optimize imports in this order: android → androidx → third-party → java → `pk.gov.pbs`.
  - Keep lines at 120 characters at most.
  - Spell-check comments and commit messages (the IDE inspection does this).

### 2.17 Tests
- Only the template `addition_isCorrect` tests exist.
- **Do instead:**
  - Every bug fix comes with a test that fails before the fix.
  - Every new public class gets unit tests. Name them `methodName_condition_expectedResult()`.
  - Put JSON form fixtures in `src/test/resources`.

---

## 3. Design rules for new code

1. **Program to interfaces at module boundaries.** Apps depend on `IValidator`, `IFormRepository`, and so on, not on concrete internals. Use `api` vs `implementation` in Gradle on purpose.
2. **Factory/registry for JSON-driven creation.** A question `type` in JSON maps to an input factory, and a rule `type` maps to a validator factory. Adding a new type means registering it, not editing a `switch` statement in 5 places.
3. **Composite + Strategy for validation.** `AndRule`, `OrRule`, and `NotRule` wrap other `IValidator`s, and each validator does exactly one check.
4. **MVVM.** Activities and fragments only draw UI and forward events. Logic lives in `ViewModel`s, and data comes through repositories. No DB calls in activities.
5. **Immutability by default.** Make fields `final` where possible and return unmodifiable collections from getters.
6. **Fail fast at construction.** Validate arguments in the main constructor or `build()`, not later during use.
7. **No reflection in hot paths.** Generate code or schema at compile time (DatabaseSchemaGenerator).
8. **Resources are closed.** Always use `try (Cursor c = …) { }`.
9. **Threading is explicit.** Annotate with `@MainThread` / `@WorkerThread`, and never block the main thread.
10. **Security defaults.**
    - No secrets in source.
    - Parameterized SQL only.
    - No PII in logs or on public storage.
    - Release-sensitive behavior is driven by `BuildConfig.DEBUG`, never a hand-edited constant.

---

## 4. Templates

### Class skeleton
```java
package pk.gov.pbs.formbuilder.validator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import pk.gov.pbs.formbuilder.utils.ValueStore;

/**
 * Passes when the answer is a number within [min, max] (inclusive).
 * Either bound may be null, meaning unbounded on that side.
 */
public final class RangeValidator implements IValidator {
    private final Double mMin;
    private final Double mMax;

    public RangeValidator(@Nullable Double min, @Nullable Double max) {
        if (min == null && max == null) {
            throw new IllegalArgumentException("Either min or max must be set");
        }
        if (min != null && max != null && min > max) {
            throw new IllegalArgumentException("min (" + min + ") > max (" + max + ")");
        }
        mMin = min;
        mMax = max;
    }

    @Override
    public boolean isValid(@Nullable ValueStore answer) {
        if (answer == null) return false;
        Double value = answer.tryCastToDouble();
        if (value == null) return false;
        return (mMin == null || value >= mMin) && (mMax == null || value <= mMax);
    }

    // validate(), getErrorStatement(), getRuleStatement() omitted for brevity;
    // their messages come from string resources, not literals.
}
```

### Exception handling
```java
// Bad
try { repository.save(model); } catch (Exception e) { ExceptionReporter.handle(e); }

// Good
try {
    repository.save(model);
} catch (SQLiteException e) {
    TdsLog.e(TAG, "Failed to save section " + sectionId, e);
    throw new DataSaveException("Could not save section " + sectionId, e);
}
```

### Test naming
```java
@Test
public void isValid_valueAboveMax_returnsFalse() { … }
```

---

## 5. Commit messages

`type(module): short summary (§audit-ref)`, where type is one of `fix`, `feat`, `refactor`, `test`, `build`, `docs`, `chore`.
Example: `fix(database): keep NULL for boxed types in cursor extraction (§3.6)`.

---

## 6. Tooling to enforce this (Phase 0)

- Commit an `.editorconfig` and an Android Studio code-style XML so everyone formats the same way.
- Use Checkstyle (or the IDE inspection profile) to check: braces required, naming patterns, no unused imports, max line length 120.
- Raise lint warnings in modules as they are cleaned up, then switch on `warningsAsErrors` for those modules.

## 7. Prompt comprehension with respect to version
