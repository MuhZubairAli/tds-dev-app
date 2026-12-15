# TDS Framework — Architecture, Bug and Security Audit

**Subject:** the TDS framework modules (`TDS`, `FormBuilder`, `Database`, `DatabaseSchemaGenerator`, `GeoMap`, `Utils`), as consumed by the `TDS-Example` demo app.
**Audit date:** 2026-09-27
**Commit audited:** working tree at `c841bbc` (`master`), including the uncommitted `module/main` submodule pointer.
**Reviewer scope:** framework modules only. The `:app` module was read to understand the integration contract but is not itself the subject.

---

## 1. Method and evidence base

| Step | What was done |
|---|---|
| Static review | Every class in all six framework modules was read or swept. Architecturally central classes were read line by line; the wide leaf packages (`formbuilder.inputs.*`, `formbuilder.validator.*`, `tds.models.*`) were read selectively plus pattern-swept for the defect classes found in the core. |
| Build verification | `./gradlew :app:assembleDebug` — **exit 0**. Gradle 9.7.1, AGP 9.2.1. One Gradle deprecation: the build is *incompatible with Gradle 10*. |
| Lint verification | `./gradlew :Utils:lintDebug :Database:lintDebug :FormBuilder:lintDebug :GeoMap:lintDebug :TDS:lintDebug` |

**Lint totals (these are real, reproducible):**

| Module | Errors | Warnings |
|---|---:|---:|
| Utils | 0 | 24 |
| Database | 12 | 2 |
| FormBuilder | 1 | 94 |
| GeoMap | 1 | 22 |
| TDS | 8 | 354 |

Findings below are tagged **[verified]** when a build/lint run or an unambiguous code path confirms them, and **[analysis]** when they follow from reading the code but were not executed. Nothing here is speculative — every item cites a file, method and line.

### Severity rubric

| | Meaning |
|---|---|
| **S1 Critical** | Silent loss or corruption of collected survey data, authentication bypass, or arbitrary file write. |
| **S2 High** | Crash on current Android versions, collected data failing to reach the server, PII exposure, validation bypass. |
| **S3 Medium** | Memory/resource leaks, ANRs, excess privilege, information disclosure, maintainability hazards with a concrete failure mode. |
| **S4 Low** | Deprecations, dead code, future-proofing, hygiene. |

### Finding count

| Severity | Count |
|---|---:|
| S1 Critical | 12 |
| S2 High | 21 |
| S3 Medium | 26 |
| S4 Low | 47 |
| **Total** | **106** |

---

## 2. The three defects that cause most of the others

Before the ranked list: three small pieces of code interact to produce a disproportionate share of the risk. Fix these first; several findings below disappear or downgrade when you do.

### 2.1 `Constants.DEBUG_MODE` is hardcoded `true`

> **Status: fixed 2026-11-11 (built; training debug build checked on the emulator).** `DEBUG_MODE` is removed. It is
> replaced by `TdsConfig.isTrainingMode()` (product flavor) and `TdsConfig.isDebugBuild()`
> (`BuildConfig.DEBUG`). See `docs/DECISIONS.md`.

`module/utils/Utils/.../Constants.java:8`

```java
public static final boolean DEBUG_MODE = true;
```

This single constant is the master switch for the entire framework, and it is compiled `true` in every build, including release. It is not `BuildConfig.DEBUG`. Consequences traced in this audit:

- **Authentication is bypassed** (§3.1, §3.2).
- **Backup integrity and user verification are disabled** (§3.3).
- Every `ExceptionReporter.handle()` call **rethrows** instead of logging (§2.2).
- Sync runs every **5 minutes instead of 60** (§4.12).
- Server stack traces are shown in Toasts and the login dialog (§5.14).
- Full API response bodies — including tokens and household PII — are written to logcat (§4.9).

### 2.2 `ExceptionReporter.handle()` is inverted

> **Status: fixed 2026-11-11 (built; training debug build checked on the emulator).** `handle()` now always logs (logcat
> and an app-private, size-capped file), then rethrows only in debug builds. See
> `docs/DECISIONS.md`.

`module/utils/Utils/.../ExceptionReporter.java:17-21, 48-52`

```java
public static void handle(Throwable exception){
    if (!Constants.DEBUG_MODE)
        log(exception);
    printStackTrace(exception);
}

private static void printStackTrace(Throwable exception){
    if (Constants.DEBUG_MODE) {
        throw new RuntimeException(exception);   // <- does not print; throws
    }
}
```

With `DEBUG_MODE == true`: nothing is ever logged, and **every call rethrows as an unchecked exception**. `ExceptionReporter.handle(e)` is used as the "swallow this" idiom in roughly a hundred `catch` blocks across all six modules — including inside the ORM's field-reflection loops and cursor extraction. So a single reflective field failure mid-form does not degrade gracefully; it propagates as a `RuntimeException`.

With `DEBUG_MODE == false`: `printStackTrace` becomes a no-op and exceptions vanish with no diagnostic other than a file write (which has its own defects, §5.3).

There is no configuration of this class that both logs and continues. `printStackTrace` is also misnamed — it never prints.

### 2.3 `ActivitySection` installs a swallowing global crash handler that then calls `System.exit(0)`

> **Status: fixed 2026-11-11 (built; training debug build checked on the emulator).** Replaced by one app-wide
> `CrashHandler` (Utils) that logs the crash, runs a best-effort save of the open entry and
> then delegates to Android's handler. See `docs/DECISIONS.md`.

`module/builder/FormBuilder/.../core/ActivitySection.java:75-91` — **[verified]** by lint `DefaultUncaughtExceptionDelegation`

```java
Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
    public void uncaughtException(Thread thread, Throwable throwable) {
        try { saveOrUpdateModel(); }
        catch (InvalidQuestionStateException ex) {
            try { /* force-lock questions */ saveOrUpdateModel(); }
            catch (Exception ignore) {}
        }
        System.exit(0);
    }
});
```

The previously installed handler — including Android's own `KillApplicationHandler` and any crash reporter you add later — is never retrieved or delegated to.

**Combined effect of 2.1 + 2.2 + 2.3:** any swallowed framework error anywhere becomes a `RuntimeException`, which reaches this handler, which attempts a database write **from an arbitrary thread while the VM is in an undefined state**, swallows any failure of that write with `catch (Exception ignore) {}`, and then terminates the process silently. From the enumerator's seat the app "just closes". From the team's seat **no crash report exists anywhere** — not logcat, not Play Console, not the log file. This is why field crashes are hard to diagnose.

Three further problems with this handler specifically:

- It is installed in `onCreate` **before** `mViewModel` and `mMap` are constructed (lines 94-143), so a crash during setup causes an NPE *inside* the handler.
- The default handler is a static field on `Thread`, so the anonymous class **leaks the Activity for the process lifetime**, and fires `saveOrUpdateModel()` on destroyed activities.
- It is re-installed by every `ActivitySection`, each overwriting the last.

---

## 3. S1 — Critical

### 3.1 Authentication bypass: a dummy session is created and persisted automatically

`module/main/TDS/.../CustomApplicationBase.java:34-55`

```java
public static LoginPayload getLoginPayload(){
    if (sLoginPayload == null) {
        String payload = getSharedPreferencesManager().getString(...SHARED_PREFERENCE_LOGIN_PAYLOAD, "");
        if (!payload.isEmpty()) sLoginPayload = ...fromJson(payload, LoginPayload.class);

        if (isDeveloperMode() && sLoginPayload == null) {
            sLoginPayload = LoginPayload.getDummyPayload();
            setLoginPayload(sLoginPayload);                 // <- persisted
        }
    }
    return sLoginPayload;
}

public static Boolean isDeveloperMode(){
    return pk.gov.pbs.utils.Constants.DEBUG_MODE;           // <- hardcoded true
}
```

`isDeveloperMode()` is `DEBUG_MODE`, which is `true` in release builds. On a fresh install with no credentials, the first call to `getLoginPayload()` **manufactures a valid session and writes it to SharedPreferences**. `LoginActivity.onCreate:46-49` then sees a non-null, unexpired payload and goes straight to the main menu:

```java
if (CustomApplicationBase.getLoginPayload() != null) {
    if (CustomApplicationBase.getLoginPayload().getExpiry() > SystemUtils.getUnixTs()) {
        gotoMainMenu(); return;
    }
```

**Impact:** anyone who installs or picks up the APK is an authenticated operator without contacting the server. All downstream authorisation (block assignments, sync, backup restore) is gated on `getLoginPayload() != null`, so all of it is satisfied.

**Fix:**
```java
// Constants.java — delete the hardcoded flag
public static final boolean DEBUG_MODE = BuildConfig.DEBUG;
```
and make the developer path opt-in and build-type-scoped rather than a global constant:
```java
public static boolean isDeveloperMode(){
    return BuildConfig.DEBUG && getSharedPreferencesManager().getBoolean("devMode", false);
}
```
Then gate the dummy-payload branch on `BuildConfig.DEBUG` directly so R8 strips it from release.

> **Status: fixed 2026-11-11 (built, checked on the emulator).** `getLoginPayload()` only
> reads the saved session; it never creates one. Production builds could not create the dummy
> session since §2.1; now training builds do not either. A training build opens the login
> screen and the user taps "Training Mode" (§3.2). `LoginPayload.getDummyPayload()` is
> deprecated and unused.
>
> **Found on the way, still open:**
> - Training builds run the sync services with the dummy session and call the real server
>   (seen: `notify_version_update.php`). Whether training data can reach the ERP depends only
>   on the server rejecting the dummy token. Decision pending.
> - `res/layout/activity_login.xml` pre-fills the password field with a literal password
>   (`android:text`), in a public repository.

### 3.2 Authentication bypass: the "Training Mode" credential-free login button ships enabled

`module/main/TDS/.../activities/LoginActivity.java:73-90, 240-256`

```java
if (Constants.DEBUG_MODE) {
    (findViewById(R.id.btnTestLogin)).setOnClickListener(v -> { ... _login(); });
} else {
    (findViewById(R.id.btnTestLogin)).setVisibility(View.GONE);
}
...
public void _login(){                                     // note: public
    LoginPayload payload = new LoginPayload(
        SystemUtils.getUnixTs()+"", "Test User", "Developer", 1,
        SystemUtils.getUnixTs() + 3600 * 24 * 90, "dummy token", ...);
    doLogin(payload, configs);
}
```

The guard is again `DEBUG_MODE == true`, so the button is **visible and functional in release builds**. `_login()` mints a 90-day session with the literal token `"dummy token"` and never contacts the server. It is also `public`, so any code path (or reflection) can invoke it.

**Fix:** guard on `BuildConfig.DEBUG`, reduce `_login()` to `private`, and prefer removing the button from the release layout via a `src/debug/res` layout override rather than hiding it at runtime.

> **Status: fixed 2026-11-11 (built; training build checked on the emulator, production
> build compiled only).** The button and the red notice are `gone` in the layout and are shown
> only when `TdsConfig.isTrainingMode()` is true (set by the product flavor at build time, not
> changeable at runtime). `_login()` is now the private `loginForTraining()` and throws
> `IllegalStateException` in a production build. The views and the method are still inside
> the production APK; removing them completely would need a training/production split of the
> TDS module itself.

### 3.3 Backup integrity and user-binding checks are disabled in production

`module/main/TDS/.../CustomApplicationBase.java:110-115`

```java
if (isDeveloperMode()){
    sConfigurations.WAIT_TIME_MANUAL_MODE = 5000;
    sConfigurations.WAIT_TIME_ISSUE_REPORTS = 5000;
    sConfigurations.VERIFY_INTEGRITY_ON_BACKUP_RESTORE = false;
    sConfigurations.VERIFY_USER_ON_BACKUP_RESTORE = false;
}
```

Both flags are genuinely load-bearing — **[verified]** they are the guards at `module/main/TDS/.../activities/BackupActivity.java:798` and `:804`:

```java
if (mConfigs.VERIFY_USER_ON_BACKUP_RESTORE) { ... }
else if (mConfigs.VERIFY_INTEGRITY_ON_BACKUP_RESTORE) { ... }
```

Because `isDeveloperMode()` is always true, every real deployment takes neither branch: backup integrity verification and backup user verification are **off**. An enumerator can hand-edit a backup archive — or restore another operator's backup — and the app accepts it. Combined with the Zip Slip in §3.5 and the public-storage backup location, this is a complete survey-data tampering path.

**Fix:** as §3.1. These two flags should additionally be unconditionally `true` in release regardless of the dev-mode switch.

> **Status: fixed 2026-11-11 (built, unit tests; restore not run on a device).**
> - Production builds no longer force the checks off (§2.1). Both flags stay configurable from
>   the server (decision), but a configuration that does not mention them now keeps them on.
> - The owner check and the integrity check are independent; with `else if` the integrity
>   check never ran while the owner check was on.
> - Both restore paths check every row before the first write, so a rejected backup changes
>   nothing.
> - **New defect found and fixed:** `Table.verifyDataIntegrity()` could never succeed. The
>   check value was calculated from all public fields, including `integrityCheck` itself, so
>   setting the value changed the text it was calculated from. With the checks finally on,
>   every restore in production would have been rejected. The value is now calculated without
>   that field.
>
> **Still open:**
> - The "partial online backup" path in `BackupActivity` writes rows from the server response
>   with no check at all.
> - Writes are not in one database transaction; a database error half-way still leaves a
>   partial restore.
> - A row with `operatorId == null` passes the owner check.
> - The integrity key is a constant in a public repository and the hash is MD5 (§5.2, §5.3), so the
>   check only stops casual edits.

### 3.4 `getAllData(Class...)` silently returns zero rows — two of three backup paths back up nothing

`module/builder/FormBuilder/.../database/FormBuilderDatabase.java:166-190` and `module/db/Database/.../ModelBasedDatabaseHelper.java:618-631`

```java
// FormBuilderDatabase
public Map<String, List<?>> getAllData(Class<?>... excludeModels){
    return getAllData(false, excludeModels);
}
public Map<String, List<?>> getAllData(boolean excludeSyncedData, Class<?>... excludeModels){
    ...
    String criteria = excludeSyncedData ? "`sid` is null" : null;   // <- null
    List<?> data = queryRows(model, criteria);
```

```java
// ModelBasedDatabaseHelper
public <T> List<T> queryRows(Class<?> outputType, String... args){
    String sql = "SELECT * FROM `"+outputType.getSimpleName()+"`";
    if (args != null && args.length > 0) {
        sql += " WHERE " + args[0];        // args = new String[]{null} -> " WHERE null"
```

Passing `null` as a `String...` produces a one-element array containing `null`, not an empty array. The predicate becomes the literal `WHERE null`, which SQLite accepts as a valid always-NULL expression, so **no rows ever match**.

Callers — **[verified]** by grep:
- `BackupActivity.java:286` → `getAllData(Annexure.class, LoginPayload.class)`
- `BackupActivity.java:417` → `getAllData(Annexure.class, LoginPayload.class, InputDraft.class)`
- `BackupActivity.java:556` → `getAllData(true, ...)` — this one works, because `criteria` becomes a real predicate.

**Impact:** two of the three backup code paths silently write a backup containing **no** `Option`, `BackupHistory`, `UsageStatistics` or `InputDraft` rows. No exception, no warning, a plausible-looking archive. This is the worst kind of data-loss bug: it is only discovered when a restore is attempted.

**Fix:** in `ModelBasedDatabaseHelper.queryRows` (and the identical pattern in `delete`, `getCount`, `queryRowsMapped`, `queryRowsGrouped`), treat a blank first argument as absent:
```java
if (args != null && args.length > 0 && args[0] != null && !args[0].trim().isEmpty()) {
    sql += " WHERE " + args[0];
    ...
}
```
and in `getAllData`, pass no varargs at all rather than `null`.

> **Status: fixed 2026-11-11 (built, unit tests; backup not run on a device).**
> - `queryRows`, `queryRowsMapped`, `queryRowsGrouped` and `getCount` treat a blank criteria
>   (null, empty or spaces) as "no criteria".
> - `FormBuilderDatabase.getAllData` no longer passes a null criteria.
> - `delete(modelClass, criteria)` with a blank criteria now throws
>   `IllegalArgumentException`. It used to delete nothing; treating it as "no criteria" would
>   have deleted every row.
> - Also fixed in `delete`: with selection arguments the statement was executed a second time
>   without them (missing `return`).
>
> **Found on the way, still open:** `queryRowsFromWith` copies its selection arguments from
> the wrong position (`arraycopy(args, 1, …)` should start at 2), so it passes the criteria
> text as the first argument and drops the last one.

### 3.5 Zip Slip — arbitrary file write from an archive

`module/utils/Utils/.../FileManager.java:763-795`

```java
public int decompress(String outputDirectoryName) throws IOException {
    ...
    while ((entry = zipIn.getNextEntry()) != null) {
        String entryName = entry.getName();
        String outputPath = extractTo + File.separator + entryName;   // no validation
        File outputFile = new File(outputPath);
        ...
        FileOutputStream fos = new FileOutputStream(outputFile);
```

The entry name is taken verbatim from the archive and concatenated into a path. An entry named `../../databases/<cnic>_v12.db` escapes the extraction directory and **overwrites the live survey database**. There is no canonical-path check, no entry count limit and no uncompressed-size limit (so also a zip-bomb DoS).

**The full chain** (each link verified independently):

1. `ZipDownloadManager.download():33` writes the archive to `Environment.DIRECTORY_DOWNLOADS` — **world-readable and world-writable** public storage.
2. `ZipDownloadManager:69` registers the completion receiver `RECEIVER_EXPORTED`, so **any app** can forge `ACTION_DOWNLOAD_COMPLETE` with a guessable sequential `EXTRA_DOWNLOAD_ID`.
3. Between download and extraction the file is unprotected — a malicious app with storage access, or the enumerator via a file manager, replaces it (TOCTOU).
4. There is **no checksum or signature** on the archive.
5. `decompress()` extracts it with unrestricted paths.

So both threat actors you named reach arbitrary file write in the app's private data directory.

**Fix:**
```java
File canonicalTarget = extractTo.getCanonicalFile();
File outputFile = new File(extractTo, entryName).getCanonicalFile();
if (!outputFile.toPath().startsWith(canonicalTarget.toPath()))
    throw new IOException("Blocked path traversal in zip entry: " + entryName);
```
Also: cap entry count and total inflated bytes; extract to app-private storage (`getExternalFilesDir`/`getFilesDir`), not `DIRECTORY_DOWNLOADS`; switch the receiver to `RECEIVER_NOT_EXPORTED` (the system delivers `ACTION_DOWNLOAD_COMPLETE` explicitly, so exporting buys nothing); verify a server-provided SHA-256 before extracting; wrap the streams in try-with-resources.

> **Status: partly fixed 2026-11-11 (built, unit tests; restore not run on a device).**
> Link 5 of the chain is closed: `FileManager.DirectoryOperator.decompress()` now uses the new
> `pk.gov.pbs.utils.ZipExtractor`, which rejects an entry that points outside the extraction
> folder, more than 2000 entries, or more than 512 MB of extracted data, and closes its
> streams.
>
> **Link 4 (2026-11-11, emulator: backup made, signature file present, restore in a training
> build works):** local and full online backups now contain `signature.txt`, an HMAC-SHA256
> over `user.json` and `main.json` (`pk.gov.pbs.tds.util.BackupSignature`). With the integrity
> check on, a restore stops when the signature does not match; a backup without a signature
> (older version) is restored only after the user confirms. The key is the built-in
> `INTEGRITY_CHECK_KEY` (decision), so this stops damage and casual editing, not someone who
> reads the public source (§5.2). Partial online backups have no archive and no signature.
>
> **Still open (links 1-3), by decision for now:** the archive is downloaded to and extracted
> in the public Downloads folder; local backups stay in public `/TDS/<app>/backups/`; the
> download receiver is `RECEIVER_EXPORTED`.
>
> **Found on the way, still open:** results of `FileOperator.write()` are ignored when a
> backup is written; `restoreLocal` and `fullBackupOnline` clean up the wrong folder
> (`.../backups/<user>` and `TDS/backups/...`), so extracted folders and uploaded zips stay
> on public storage. Note on the receiver:
> Android's documentation asks for `RECEIVER_EXPORTED` for `ACTION_DOWNLOAD_COMPLETE`, so
> switching it to not-exported needs a test on the target devices first.

### 3.6 `extractFieldFromCursor` is missing `break` after every boxed-type case — NULL silently becomes 0/false

`module/db/Database/.../DatabaseUtils.java:259-319`

```java
case "Integer":
    o = c.isNull(columnIndex) ? null : (T) Integer.valueOf(c.getInt(columnIndex));
case "int":                                                  // <- falls through
    o = (T) Integer.valueOf(c.getInt(columnIndex));
    break;
```

The same omission repeats for `Long`/`long`, `Double`/`double`, `Boolean`/`boolean`, `Float`/`float`, `Byte`/`Short`/`byte`/`short`, and `Byte[]`/`byte[]`. Every boxed case computes the correct null-aware value and then has it **immediately overwritten** by the primitive case.

**Impact:** the entire null-handling contract of the ORM's single-column reader is void. A database NULL — which in a survey means *not answered* — is returned as `0`, `0.0` or `false`, indistinguishable from a real zero answer. This corrupts analysis silently and permanently.

A concrete instance: `OptionDao.java:73` runs `SELECT max(sid) FROM Option`, which returns NULL on an empty table. Via `queryLong` (same class of bug, `ModelBasedDatabaseHelper:1119-1126`) this becomes `0`, so `OPTIONS_LAST_ID_KEY` resets to 0 and the options sync re-downloads the whole option set on every run.

**Fix:** add `break;` after each boxed case, and add a `default:` that throws `UnsupportedDataType` so unmapped types fail loudly rather than silently returning null.

> **Status: fixed 2026-11-11 (built, unit tests; app smoke-tested on the emulator).**
> `extractFieldFromCursor` returns null for a database NULL for every type and throws
> `IllegalArgumentException` for an unsupported type. `queryLong` / `queryDouble` return null
> for NULL. Also fixed: `Byte` / `byte` were read as `Short` (ClassCastException).

### 3.7 Boolean values do not survive a database round trip

Write path — `ModelBasedDatabaseHelper.getContentValuesFromModel():168-181`:
```java
values.put(field.getName(), field.get(o) != null ? field.get(o).toString() : null);
```
Read path — `DatabaseUtils.extractObjectFromCursor():219-226` and `DbRow.getBoolean():81-86`:
```java
case "boolean": f.set(o, c.getInt(columnIndex) == 1); break;
```

`toString()` on a `Boolean` yields `"true"` / `"false"`. The column is declared `BOOLEAN` (NUMERIC affinity); SQLite cannot coerce `'true'` to a number, so it is stored as TEXT. `Cursor.getInt()` on the TEXT `'true'` returns `0`. Therefore **`true` is written and `false` is read back — for every boolean field in every model.** **[analysis, high confidence]**

The same `toString()` write path destroys `byte[]`/`Byte[]` fields: `field.get(o).toString()` on an array yields `"[B@1f2e3d4"`, so **BLOB contents are replaced by an identity hash string** and are unrecoverable, while `extractObjectFromCursor` reads them back with `c.getBlob()`.

**Fix:** type-dispatch on the write side instead of calling `toString()`:
```java
Object v = field.get(o);
if (v == null) values.putNull(name);
else if (v instanceof Boolean) values.put(name, (Boolean) v);
else if (v instanceof byte[]) values.put(name, (byte[]) v);
else if (v instanceof Number) values.put(name, ((Number) v).doubleValue()); // or narrow by type
else values.put(name, v.toString());
```
Note this is a **schema-compatible but data-incompatible** change: existing rows hold `'true'`/`'false'` text. Ship a one-off migration that rewrites those columns.

> **Status: fixed 2026-11-11 (built, unit tests).** Values are written through
> `DatabaseUtils.putColumnValue`: boolean as 1 / 0, `byte[]` / `Byte[]` as bytes, the rest as
> text as before. Booleans are read through `parseBoolean`, which accepts 1 / 0 and the old
> text "true" / "false", so rows written by older versions read correctly without a data
> migration. **Open:** SQL that compares a boolean column with 1 does not match old rows
> that hold the text "true"; byte arrays already stored as "[B@..." are lost.

### 3.8 `ValueStore` locale-formats every numeric answer, then parses it locale-insensitively

`module/builder/FormBuilder/.../utils/ValueStore.java:54-85, 101-129`

```java
public void setValue(int val){    this.mStoredValue = String.format("%d", val); }            // no Locale
public void setValue(long val){   this.mStoredValue = String.format("%d", val); }            // no Locale
public void setValue(double val){ this.mStoredValue = String.format(Locale.getDefault(),"%f",val); }
...
public int toInt(){       return Integer.parseInt(this.mStoredValue); }
public double toDouble(){ return Double.parseDouble(this.mStoredValue); }
```

`ValueStore` is the container for **every answer in every form**, and it stores everything as a `String`.

- `String.format("%d", …)` with no `Locale` uses the default locale. On a tablet set to Urdu (`ur-PK` — and `LabelProvider.java:24` defines `PK_LOCALE = new Locale("ur","PK")`, so Urdu is an expected configuration), `%d` renders **Eastern Arabic-Indic digits** (`١٢٣`). `Integer.parseInt("١٢٣")` throws `NumberFormatException`.
- `String.format(Locale.getDefault(), "%f", val)` produces a comma decimal separator in comma-decimal locales, and always six decimal places, so `1.5` becomes `"1.500000"` or `"1,500000"`. `Double.parseDouble` is locale-**insensitive** and requires `.` — so it throws.
- `toDouble(int)` / `toFloat(int)` / `toNumber()` re-format with `String.format` and re-parse, guaranteeing the failure in any comma-decimal locale.

**Impact:** on any tablet whose locale is not `en`-like, numeric answers — incomes, ages, land area, GPS coordinates — are stored in an unparseable form. Combined with §2.2/§2.3 the resulting `NumberFormatException` does not surface as a validation error; it terminates the process via `System.exit(0)` and the in-progress form is lost. This is the mechanism most likely behind unexplained field crashes. The 15 `[DefaultLocale]` lint warnings are **not** cosmetic. **[verified — lint flags the sites; the locale behaviour is JDK-specified]**

**Fix:** always use `Locale.ROOT` for machine-readable serialisation.
```java
public void setValue(int val){    this.mStoredValue = String.format(Locale.ROOT, "%d", val); }
public void setValue(double val){ this.mStoredValue = Double.toString(val); }   // round-trip safe, no padding
```
Use `Locale.getDefault()` only where the string is displayed to a person, never where it is stored or re-parsed. Longer term, see §7.3 — `ValueStore` should not be stringly typed at all.

> **Status: fixed 2026-11-11 (built, unit tests).** All formatting in `ValueStore` uses
> `Locale.ROOT`; the stored forms are unchanged on English devices ("%f" still gives six
> decimals). **Open:** values that were already stored with a comma decimal separator on
> other locales still fail in `toDouble()`.

### 3.9 `ValueStore.Zero` / `One` / `Two` / `Empty` are shared mutable globals

`module/builder/FormBuilder/.../utils/ValueStore.java:8-11, 50-52`

```java
public static final ValueStore Zero  = new ValueStore(0);
public static final ValueStore One   = new ValueStore(1);
public static final ValueStore Two   = new ValueStore(2);
public static final ValueStore Empty = new ValueStore("");
...
public void setValue(@NonNull String str){ this.mStoredValue = str; }   // public mutator
```

`final` protects the reference, not the object. Any code that obtains one of these constants and calls `setValue(...)` on it — directly, or because the reference was handed to an input adapter that writes the user's answer into the object it was given — **permanently redefines `ValueStore.Zero` for the whole process**. Every skip pattern, validation rule and comparison that references `ValueStore.Zero` afterwards silently evaluates against the wrong value, in every section, until the process restarts.

**Fix:** make `ValueStore` immutable (remove the public `setValue` family; return new instances from `with*` methods), or at minimum make the constants defensive:
```java
public static ValueStore zero(){ return new ValueStore(0); }
```
If the mutable API must stay for compatibility, keep the constants but add an `immutable` flag that makes `setValue` throw.

> **Status: fixed 2026-11-11 (built, unit tests).** `Zero`, `One`, `Two` and `Empty` are
> read-only; `setValue` on them throws `UnsupportedOperationException`. Other `ValueStore`
> objects stay mutable (the inputs write answers into them).

### 3.10 Validation bypass: compound AND/OR rules are never evaluated — **fixed 2026-12-15**

**Status:** `isValid()` evaluates `(rule AND every AND part) OR any OR part`; `OptionalValidator` uses `isValid()` of its rule; messages name the failed part (`getFailureErrorStatement()`). No form used `addConjunct` (TDS, dev app, Drug Use Survey, HIES/HBS/LFS maps searched). Tests: `ValidatorConjunctTest`.

`module/builder/FormBuilder/.../validator/Validator.java:11-56` — **[verified]** by grep: `andConjuncts` and `orConjuncts` are written in `addConjunct` and **read nowhere in the codebase**

```java
protected List<Validator> andConjuncts;
protected List<Validator> orConjuncts;
...
public Jump validate(ValueStore data){
    result = isValid(data); // && conjunction;      <- the conjunction is commented out
```

`addConjunct(Operator, Validator)` collects sub-validators and returns `this`, so the fluent API reads as if it works. It does not. Any rule composed with `addConjunct` **validates only the base predicate** and silently ignores every conjunct.

**Impact:** every multi-condition consistency check written against this API is inert. Invalid combinations pass and enter the dataset. For a statistical survey, silently non-functional validation is worse than no validation, because the team believes the checks are running.

**Fix:**
```java
public boolean isValid(ValueStore answer){
    boolean base = predicate(answer);
    if (andConjuncts != null)
        for (Validator v : andConjuncts) base &= v.isValid(answer);
    if (orConjuncts != null && !orConjuncts.isEmpty()) {
        boolean any = base;
        for (Validator v : orConjuncts) any |= v.isValid(answer);
        base = any;
    }
    result = base;
    return result;
}
```
Then write a unit test per validator — this package is pure logic with no Android dependencies and is the easiest part of the framework to test.

### 3.11 Validation bypass: `Validator.construct` discards the conditional validator it builds

`module/builder/FormBuilder/.../validator/Validator.java:99-108`

```java
default:
    if (validatorString.contains("@")) {
        String[] subVal = validatorString.split("@");
        if (subVal.length == 2) {
            new OptionalValidator(construct(subVal[1]));   // <- constructed, never returned
        } else
            throw new IllegalArgumentException("Invalid Validator String");
    }
    return new OptionalValidator();                        // <- always this
```

The `OptionalValidator` wrapping the real sub-validator is allocated and thrown away. Control falls through to `return new OptionalValidator()`, whose `predicate` is:

```java
// OptionalValidator.java:46-52
if (valueStore == null || valueStore.isEmpty() || mValidator == null) return true;
```

With `mValidator == null` it **returns `true` for every input**. So every conditional rule expressed as `"<condition>@<validator>"` in a form definition accepts anything.

**Fix:** `return new OptionalValidator(construct(subVal[1]));`

Also in this method: `case "length"` does `Integer.parseInt(vargs[1])` with no length or format check, so a typo in a form definition string throws `ArrayIndexOutOfBoundsException` or `NumberFormatException` during form setup — which, per §2.3, kills the process. Validate `vargs.length` and wrap the parse.

> **Status: fixed 2026-11-12 (built, unit tests).** `Validator.construct("optional@RULE")`
> returns the optional validator with its rule. An unknown rule is now an
> `IllegalArgumentException` instead of becoming "optional"; `optional`, `none` and an empty
> text mean optional. `natural` and `positive` were added.

### 3.12 A model version bump orphans all previously collected data

`module/builder/FormBuilder/.../database/FormDatabase.java:19-39` and `FormBuilderDatabase.java:118-132`

```java
public static String deriveDatabaseName(LoginPayload payload, IMetaManifest manifest){
    return payload.getUserName()+"_v" + manifest.getVersion() + ".db";
}
```

The database **filename embeds the schema version**. When the version changes, `getInstance` opens a *different file*. This is clearly deliberate, and it is a sensible defence against the destructive `onUpgrade` in the same class hierarchy (§4.1) — credit where due. But it is only half a migration strategy:

- The **old database file is never read, migrated, exported or deleted.** Any households collected but not yet synced under the previous version become invisible to the app while still occupying storage. From the enumerator's point of view the data is gone; from the disk's point of view it is still there, forever.
- `FormBuilderDatabase.evaluateVersion():122-132` derives the version as a **sum** of `@Table.version` values. Two offsetting edits (bump one model 1→2, drop another 2→1) leave the sum unchanged, so the filename is unchanged, `onUpgrade` is not called, and the app opens an **old schema with new model classes** → `no such column` at the first query.
- `deriveDatabaseName` dereferences `payload` with **no null check**; `FormRepository.getInstance():35-36` calls it with `CustomApplicationBase.getLoginPayload()`, which can be null → NPE.
- The filename contains `payload.getUserName()`, which is the operator's **CNIC** (`LoginActivity:131` validates it as a 13-digit CNIC). A national ID number therefore appears as a filename in `/data/data/<pkg>/databases/`, visible in `adb shell ls`, bug reports and backups.

**Fix:** keep the version-suffixed filename as a safety net, but add (a) a startup check that scans for older `*_v*.db` files and offers/forces an export-and-sync before they are abandoned, (b) a real `onUpgrade` using `ALTER TABLE ADD COLUMN` for additive changes and a copy-migrate-swap for the rest, (c) a **monotonic** explicit version integer instead of a sum, (d) a null guard, and (e) a hashed or opaque operator id in the filename rather than the raw CNIC.

> **Status: fixed 2026-11-12 (built, unit tests; file adoption checked on the emulator).**
> - The file names are fixed: `<user name>.db` and `Main.db`. The newest old `_v<N>` file is
>   renamed to the fixed name on first start and upgraded in place
>   (`DatabaseFileAdopter`); other old files are left in place and logged.
> - The version stays the sum of the models' `@Table(version)` (decision). Because a sum can
>   also go down (a model removed), `onDowngrade` does the same safe work as `onUpgrade`
>   instead of refusing to open the database.
> - `deriveDatabaseName` throws a clear `IllegalStateException` when nobody is logged in.
> - The CNIC stays in the file name (decision).
>
> - Each model's version is recorded in the table `_model_versions` and compared on every
>   open, so two offsetting version changes (same sum) are still found and upgraded.
>
> **Open:** unsynced data in older `_v<N>` files that were not the newest is still not
> offered for export; in training builds every "Training Mode" login creates a new user name
> (a timestamp) and therefore a new, empty survey database.

---

### 3.13 A save that does not leave the section makes the next save insert the entry again

`modules/main/TDS/.../section_fragments/SectionFragment.java` (`saveOrUpdateModel`),
`HouseholdSectionFragment`, `RosterSectionFragment`, `IterativeMemberSectionFragment`
(`extractStoreSectionModel`, `updateStoreSectionModel`). Found 2026-11-12 while building the
Drug Use Survey; not part of the original audit.

```java
return (mViewModel.getResumeModel() == null)
        ? extractStoreSectionModel(status)   // insert
        : updateStoreSectionModel(status);   // update
```

The resume model was the only thing that told a save to update instead of insert, but the save
methods left it `null` after an insert and set it back to `null` after an update (the roster
also cleared the current member, the iterative section the iteration number). That is only
right when the form is cleared straight after the save. When the save succeeds and the form
stays on screen ("Go to next section" in the last section, "Previous Section" in the first
one), the next save inserted the same entry again:

- **Roster:** every insert gets a new serial number, so the same member was stored twice
  (reproduced: serial numbers 5 and 6 with the same name).
- **Household and member sections:** the unique key rejected the second insert; no data was
  lost, but every tab and "Previous Section" then answered "save failed" until Exit.
- **Iterative sections:** by the code the same as the roster (a new iteration number);
  not reproduced before the fix.

**Fix:** a save must not forget which stored entry the form belongs to; only clearing the form
for a different entry may do that.

> **Status: fixed 2026-11-12 (built; checked on the emulator in both apps).**
> - After an insert or a real update the stored model is kept as the resume model
>   (`SectionFragment.rememberStoredEntry`).
> - The "forget" steps moved to `SectionFragment.forgetCurrentEntry()`, called from
>   `repeatSection()` and from `IterativeMemberSectionFragment.switchToMember`. The roster
>   also forgets the current member there, the iterative section the iteration number.
> - Checked: roster (new member saved three times gives one row; edit a saved member twice
>   keeps its serial number; repeat gives a blank form and the next number), last member
>   section and last household section ("Go to next section" twice, then a tab), member
>   section (edit, switch member and back), trips (three iterations, edit the second, switch
>   member and back).
>
> **Open:** the old `ActivitySection*` classes in FormBuilder have the same pattern and are
> left as they are (decision 2026-11-12). There is no automated test: the fragments need
> Android. The roster's member spinner keeps the label made at insert time ("07. Name"
> without relation and age) until the section is opened again; seen during the check, not
> caused by this change.

---

## 4. S2 — High

### 4.1 `onUpgrade` drops every table

`module/db/Database/.../ModelBasedDatabaseHelper.java:82-91`, and the overrides `FormDatabase.java:61-67`, `FormBuilderDatabase.java:158-164`

```java
public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    for (Class<?> m : getModels()){ dropTable(m, db); }
    onCreate(db);
}
```

Unconditional destruction of all collected data on any version increase. Mitigated in practice by §3.12 (the filename changes, so `onUpgrade` is rarely reached) — but it is the documented behaviour of the framework's base ORM, it is reachable whenever the derived name collides (§3.12), and it is the first thing a new consumer of `Database` will inherit. It should not exist in a data-collection framework.

Additionally `ModelBasedDatabaseHelper.getConsolidatedVersion():106-116` derives the version by summing `@Table.version`, so **adding a new model silently increments the version** and arms this path.

**Fix:** make `onUpgrade` `abstract` (forcing every consumer to make a conscious decision), or default it to a safe additive migration that adds missing columns and refuses to drop. Never sum versions.

> **Status: fixed 2026-11-12 (built, unit tests; an upgrade without schema change ran on the
> emulator, adding a column on a device is not yet tried).** `onUpgrade` no longer drops
> tables in `ModelBasedDatabaseHelper`, `FormDatabase` and `FormBuilderDatabase`. It runs
> `onMigrateModel` for each model whose version changed (hand-written steps;
> `IMetaManifest.onMigrateDatabase(db, model, oldVersion, newVersion)` for the survey
> database) and then `upgradeSchema`, which creates missing tables and adds missing columns
> (`SchemaUpgradePlanner`). A changed column type or a new key/unique column is refused with
> an error and the upgrade is rolled back. `onDowngrade` does the same as `onUpgrade`.

### 4.2 `startForeground()` without a foreground service type crashes on Android 14+

`module/main/TDS/.../services/SyncService.java:77` — **[verified]** lint error `ForegroundServiceType`

```java
startForeground(SERVICE_NOTIFICATION_ID, notification);
```

The `<service android:name="...SyncService">` declaration in `module/main/TDS/src/main/AndroidManifest.xml:7` has **no `android:foregroundServiceType`**. Since the app targets SDK 36, Android 14+ throws `MissingForegroundServiceTypeException`. `SyncServiceInitiate:13` starts this service on **every device boot**, so this crashes on boot on every modern tablet.

**Fix:** declare the type in the manifest and pass it at the call site.
```xml
<service android:name="pk.gov.pbs.tds.services.SyncService"
         android:exported="false"
         android:foregroundServiceType="dataSync" />
```
```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
```
```java
ServiceCompat.startForeground(this, SERVICE_NOTIFICATION_ID, notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
```

### 4.3 `registerReceiver` without an export flag crashes on Android 14+

**[verified]** lint errors `UnspecifiedRegisterReceiverFlag`

- `module/main/TDS/.../activities/fragments/ViewListingEntriesFragment.java:80`
- `module/main/TDS/.../util/ZipDownloadManager.java:71`

Both have an `SDK_INT >= TIRAMISU` branch that passes a flag and an `else` branch that does not — but the `else` branch is still *compiled* and lint resolves the unflagged overload as reachable for the non-system action. With `targetSdk 36`, registering a receiver for a non-system broadcast without `RECEIVER_EXPORTED`/`RECEIVER_NOT_EXPORTED` throws `SecurityException`.

`ZipDownloadManager:69` additionally uses `RECEIVER_EXPORTED` where `RECEIVER_NOT_EXPORTED` is correct (see §3.5).

**Fix:** use `ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)` and delete the legacy branches — `minSdk` is 26/29, so the compatibility helper covers everything.

### 4.4 `jobFinished()` is never called — failed syncs are never retried

`module/main/TDS/.../services/SyncScheduler.java:56-128` — **[verified]** by grep: no occurrence of `jobFinished` anywhere in the module

```java
public boolean onStartJob(JobParameters jobParameters) {
    ...
    return true;                       // "work continues on another thread"
}

public boolean onStopJob(JobParameters jobParameters) {
    return false;                      // "do not reschedule"
}
```

`return true` promises the framework that the job will call `jobFinished(params, needsReschedule)` when done. Nothing ever does. Consequences:

- The JobScheduler wakelock is held until the system's execution limit (10 minutes) force-stops the job — repeated **battery drain** on a field tablet.
- When the system force-stops it, `onStopJob` returns `false`, so **the job is not rescheduled**. A sync that failed because the enumerator was out of coverage is never retried.
- Because the job is still considered running, re-scheduling the same job id **replaces** it, cancelling in-flight uploads.

**Impact:** completed households can sit on the tablet unsynced indefinitely, with the UI showing that a sync was scheduled. This is the most likely cause of "the data was on the tablet but never arrived".

**Fix:** track outstanding Volley requests per job and call `jobFinished(params, /* needsReschedule = */ anyFailed)` when the last one settles; return `true` from `onStopJob` so interrupted work is retried. Better: replace this hand-rolled JobService with `androidx.work.WorkManager`, which gives you retry with exponential backoff, constraint handling and observability for free.

### 4.5 Exported service and receiver with no permission — external trigger, spoofing and crash

`module/main/TDS/src/main/AndroidManifest.xml:7-8` — **[verified]** lint warnings `ExportedService`, `ExportedReceiver`

```xml
<service  android:name="pk.gov.pbs.tds.services.SyncService" android:exported="true"/>
<receiver android:name="pk.gov.pbs.tds.services.SyncService$SyncBroadcastReceiver" android:exported="true">
    <intent-filter>
        <action android:name="pk.gov.pbs.tds.services.SyncService.SYNC_READY"/>
        <action android:name="pk.gov.pbs.tds.services.SyncService.LISTING_SYNC_READY"/>
    </intent-filter>
</receiver>
```

reinforced in code at `SyncService.java:61` with `RECEIVER_EXPORTED`. Any app on the device, with no permissions, can start the sync service and inject broadcasts. The receiver then does:

```java
// SyncService.java:216-229
String household = intent.getStringExtra(BROADCAST_EXTRA_HOUSEHOLD);
if (household != null && !household.isEmpty()){
    instance.scheduleSyncTask(household.split(","));
}
} else if (Objects.requireNonNull(intent.getAction())       // <- line 224
        .equalsIgnoreCase(BROADCAST_ACTION_LISTING_ENTRY_COMPLETED) && isRunning()) {
```

and that untrusted string reaches:

```java
// SyncScheduler.java:74-78
for (String hh : hhIDs){
    String[] hhData = hh.split("@");
    syncForm(hhData[1], Integer.parseInt(hhData[0]));      // no length/format validation
```

Three exploitable outcomes, all from an unprivileged app:
1. Send `hh_identity = "x"` → `hhData[1]` → **`ArrayIndexOutOfBoundsException`**.
2. Send `hh_identity = "a@b"` → `Integer.parseInt("a")` → **`NumberFormatException`**.
3. Send an intent with a **null action** → `Objects.requireNonNull` at line 224 → **NPE**.

Each crashes the sync path; per §2.3 the process exits. A trivial local DoS on data collection.

**Fix:** `android:exported="false"` on both, `RECEIVER_NOT_EXPORTED` in code, and validate the payload:
```java
String[] parts = hh.split("@", 2);
if (parts.length != 2) continue;
Integer hhNo = tryParseInt(parts[0]);
if (hhNo == null || parts[1].isEmpty()) continue;
syncForm(parts[1], hhNo);
```
Replace `Objects.requireNonNull(intent.getAction())` with a null-safe `Objects.equals` comparison, as the first branch already does. If a genuinely cross-app trigger is needed, define a `signature`-protection-level custom permission.

### 4.6 Household GPS coordinates are broadcast device-wide with no restriction

`module/utils/Utils/.../location/LocationService.java:495-497, 519-521`

```java
Intent intent = new Intent(BROADCAST_ACTION_LOCATION_CHANGED);
intent.putExtra(BROADCAST_EXTRA_LOCATION_DATA, location);
sendBroadcast(intent);
```

No `setPackage()`, no receiver permission. `BROADCAST_ACTION_LOCATION_CHANGED` is a well-known constant string. **Any app on the device — with no permissions at all — can register a receiver for it and harvest the precise coordinates of every surveyed household in real time.** The same applies to the provider-disabled broadcast at line 497.

Lint independently flags three sibling instances in `SyncScheduler.java:158, 183, 217` as `UnsafeImplicitIntentLaunch` — **[verified]** — where sync status broadcasts (carrying household identifiers) are sent the same way.

**Fix:** restrict every internal broadcast to the app.
```java
Intent intent = new Intent(BROADCAST_ACTION_LOCATION_CHANGED);
intent.setPackage(getPackageName());
intent.putExtra(BROADCAST_EXTRA_LOCATION_DATA, location);
sendBroadcast(intent);
```
For purely in-process events prefer a `LiveData`/`SharedFlow` or a local event bus and stop using system broadcasts for them at all.

### 4.7 `startActiveMode(Context)` silently starts the service in IDLE — no location is ever captured — **fixed 2026-12-15**

**Status:** the mode is always sent (Utils); Splash and Login start PASSIVE (user); screens that need a location switch to ACTIVE. Checked on the T80 with `dumpsys location`.

`module/utils/Utils/.../location/LocationService.java:229-259`

```java
public synchronized static void start(Context context, Mode serviceMode, Class<? extends Context> pendingIntentClass) {
    ...
    Intent intent = new Intent(context, LocationService.class);
    if (pendingIntentClass != null) {
        Bundle bundle = new Bundle();
        bundle.putParcelable(BROADCAST_EXTRA_NOTIFICATION_INTENT, PendingIntent.getActivity(...));
        bundle.putSerializable(BROADCAST_EXTRA_SERVICE_MODE, serviceMode);   // <- inside the if
        intent.putExtras(bundle);
    }
```

The service mode is only attached when a pending-intent class is supplied. The one-argument overloads — `startActiveMode(context)`, `startPassiveMode(context)` (lines 205, 213, 221) — pass `null`, so the mode extra is never sent. `onStartCommand:152` therefore defaults to:

```java
Mode serviceMode = Mode.IDLE;
```

and `setModeIdle()` calls `mLocationManager.removeUpdates(...)` and requests nothing.

**Impact:** any caller using the one-argument overload gets a foreground service with a "Location Service" notification that **never requests a location fix**. Geotagging silently produces nothing. The notification makes it look like it is working.

**Fix:** move the `putSerializable` for the mode out of the conditional.

### 4.8 A timeout hands the caller a fabricated location at (0, 0) — **by design, made explicit 2026-12-15**

**Status:** (0, 0) is the agreed "location not found" marker (user); built by `ILocationChangeCallback.notFound()`, recognised by `LocationUtils.isValidLocation()`. See DECISIONS 2026-12-15.

`module/utils/Utils/.../CustomActivity.java:709-715`

```java
mLocationProgressDialog.setTimeout(timeout, new Runnable() {
    public void run() {
        mLocationService.removeLocationChangedOTC("location_request");
        callback.onLocationChange(new Location("mockLocation"));    // lat=0.0, lon=0.0
    }
});
```

On GPS timeout the callback receives a brand-new `Location` whose latitude and longitude are `0.0`, indistinguishable from a real fix at Null Island. There is no flag telling the caller this is synthetic. `LoginActivity.login():120-123` uses exactly this path with a 30-second timeout, so a login recorded during poor reception is geotagged at (0, 0); any question handler that stores the callback's location does the same for a household.

**Fix:** signal failure explicitly rather than inventing data.
```java
public interface ILocationChangeCallback {
    void onLocationChange(Location location);
    default void onLocationUnavailable() {}
}
```
Call `onLocationUnavailable()` on timeout and make callers persist NULL coordinates plus a "location unavailable" reason code. At minimum, check `"mockLocation".equals(location.getProvider())` before storing — but an explicit callback is far better than a sentinel.

### 4.9 Full API response bodies, including tokens and PII, are written to logcat

`module/utils/Utils/.../web/GsonWebRequest.java:104-108`

```java
String json = new String(response.data, HttpHeaderParser.parseCharset(response.headers));
if (Constants.DEBUG_MODE)
    Log.d("GsonWebRequest", "parseNetworkResponse: " + json);
```

`DEBUG_MODE` is `true` in release, so every response body is logged verbatim: the login response (bearer token, CNIC, phone, address, date of birth), listing data, household data. Logcat is reachable via `adb`, bug reports, and any diagnostic tooling on the device.

Related unconditional logging: `SyncService.java:54, 69, 95, 144, 164, 215, 218` and `SyncScheduler.java:57, 73, 77, 176` log household identifiers and counts with no `DEBUG_MODE` guard at all.

**Fix:** remove the body logging outright, or gate it on `BuildConfig.DEBUG` and truncate. Never log a response that can contain a credential.

### 4.10 Non-Latin-1 text is silently mangled on multipart upload

`module/utils/Utils/.../web/MultipartWebRequest.java:98-99, 121-127`

```java
dos.writeBytes("Content-Disposition: form-data; name=\"" + name + "\"" + LINE_END);
dos.writeBytes(LINE_END);
dos.writeBytes(value);                       // DataOutputStream.writeBytes
```

`DataOutputStream.writeBytes(String)` writes **only the low 8 bits of each char** — it is a documented lossy ASCII path. Any character outside Latin-1 is corrupted. For a Pakistani survey collecting names and addresses in Urdu script, **every uploaded Urdu string is destroyed**. The same applies to the filename at line 99.

**Fix:**
```java
private void writeFormField(DataOutputStream dos, String name, String value) throws IOException {
    dos.write((TWO_HYPHENS + BOUNDARY + LINE_END).getBytes(StandardCharsets.UTF_8));
    dos.write(("Content-Disposition: form-data; name=\"" + name + "\"" + LINE_END).getBytes(StandardCharsets.UTF_8));
    dos.write(("Content-Type: text/plain; charset=UTF-8" + LINE_END + LINE_END).getBytes(StandardCharsets.UTF_8));
    dos.write(value.getBytes(StandardCharsets.UTF_8));
    dos.write(LINE_END.getBytes(StandardCharsets.UTF_8));
}
```

### 4.11 The whole upload is buffered in memory, and a failed body is sent anyway

`module/utils/Utils/.../web/MultipartWebRequest.java:85-119`

```java
public byte[] getBody() {
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    ...
    try { ... while ((read = fis.read(buffer)) != -1) dos.write(buffer, 0, read); ... }
    catch (IOException e) { ExceptionReporter.handle(e); }
    return bos.toByteArray();                    // <- returns a truncated body on failure
}
```

Two problems. First, the entire file is held in a `ByteArrayOutputStream` and then copied again by `toByteArray()` — **two full in-memory copies** of a backup archive. On a low-RAM field tablet with a multi-megabyte backup this is an `OutOfMemoryError`. Second, if the read fails midway the exception is swallowed and a **truncated multipart body is uploaded**, which the server may well accept as a complete submission — silent data loss with a success response.

Also in this class: `BOUNDARY` is `static final` and computed once per process (line 24), so it is reused for every request and is not random; `fis` is not closed on the exception path; and no `RetryPolicy` is set, so Volley's 2.5-second default applies to file uploads over field connections.

**Fix:** move uploads off Volley to a streaming client (OkHttp's `RequestBody` / `MultipartBody` streams from disk with no full buffer), generate a fresh random boundary per request, use try-with-resources, and let `getBody()` propagate failure rather than returning a partial body.

### 4.12 Production syncs every 5 minutes instead of every 60

`module/main/TDS/.../services/SyncService.java:41`

```java
public static final int RESCHEDULE_PERIOD = Constants.DEBUG_MODE ? 5 * 60 * 1000 : 60 * 60 * 1000;
```

`DEBUG_MODE` is `true`, so the intended hourly cadence runs at **twelve times the rate** in the field: battery drain across a fleet of tablets, and twelve times the load on `tdsapi.pbos.gov.pk`.

**Fix:** as §3.1. Consider making the period a server-supplied configuration value rather than a compile-time constant.

### 4.13 SQL injection via server-controlled table names

`module/main/TDS/.../services/SyncScheduler.java:141-156, 203-221, 329-346`

```java
for (String tbl : response.ids.keySet()) {
    int[][] ids = response.ids.get(tbl);
    ...
    mFormRepo.getDatabase().getWritableDatabase()
             .update(tbl, cv, "aid = ?", new String[]{String.valueOf(id[0])});
```

`tbl` is a **JSON key from the server response**, passed directly as the table name. `SQLiteDatabase.update` concatenates the table name into `UPDATE <table> SET …` without quoting or validation, so a key such as `Household SET status=9 WHERE 1=1 --` injects SQL.

The attack requires influence over the response, which is reachable because: there is **no certificate pinning** (§5.1), and the sync host is read from tamperable SharedPreferences (§4.14). `response.ids` is also dereferenced with no null check, so a `status == 1` response without an `ids` object throws NPE.

**Fix:** validate against the known model set before using the value.
```java
Class<?> model = mFormRepo.getDatabase().getModelClassByName(tbl);
if (model == null) { /* log and skip */ continue; }
db.update(model.getSimpleName(), cv, "aid = ?", args);
```
Add `if (response.ids == null) return;`.

### 4.14 The sync host is attacker-controllable, and the server can overwrite arbitrary preferences

`module/main/TDS/.../CustomApplicationBase.java:74-96, 142-144`

```java
public static void setConfigurations(AppConfigurations configurations){
    if (configurations.TARGET != null && !configurations.TARGET.isEmpty()) {
        setConfigurations(configurations.TARGET, configurations);   // TARGET is server-supplied
        return;
    }
    ...
}
public static void setConfigurations(String target, AppConfigurations configurations){
    getSharedPreferencesManager().edit().putString(target, ...).apply();   // arbitrary key
}
public static String getHostWebAPI() { return getConfigurations().WEB_API_HOST; }
```

Two distinct problems:

1. **`configurations.TARGET` is used as the SharedPreferences key.** A compromised or spoofed server can set `TARGET` to any key name — including `SHARED_PREFERENCE_LOGIN_PAYLOAD` or `configurations` — and **overwrite arbitrary app preferences**, which is a session-fixation and configuration-hijack primitive.
2. **`WEB_API_HOST` is read from preferences with no allowlist.** On a rooted tablet, or via a restored backup (`allowBackup="true"`), an attacker repoints all survey uploads at their own server. Note the asymmetry: `LoginActivity:145` uses the **compile-time** `Constants.WEB_API_HOST`, while all sync uses the **preference-based** host. So the token is obtained from the genuine server and the data is shipped wherever the preference points.

**Fix:** never let server data choose a storage key — use a fixed key and a typed field. Validate `WEB_API_HOST` against a compiled-in allowlist of permitted hosts before use, and store credentials in `EncryptedSharedPreferences`.

### 4.15 Household identifiers and server stack traces are written to world-readable public storage

> **Status: partly fixed 2026-11-11.** `ExceptionReporter` now writes to the app-private
> folder. `SyncScheduler`'s `sync_error.log` is still written to public storage.

`module/main/TDS/.../services/SyncScheduler.java:166-167, 229-230, 235-236, 353-354, 386-387`

```java
FileManager.getInstance(CustomApplicationBase.getInstance())
        .pathToFile("TDS", "sync_error.log").inPublic()
        .append("\n\n" + hhno + "@" + pcode + response.message + " -||- " + response.backtrace);
```

`.inPublic()` resolves to `Environment.getExternalStoragePublicDirectory(...)`. The file accumulates household identifiers plus server-side stack traces (which typically disclose file paths, table names and query fragments) in a location readable by any app with storage access and by anyone who plugs the tablet into a PC.

`ExceptionReporter.getLogsFileOperator():41` does the same for `tds_logs.log`, writing Java stack traces — whose messages routinely contain respondent values — to the external storage root.

**Fix:** write all diagnostics to `context.getFilesDir()` (app-private), redact identifiers, cap the file size with rotation, and upload rather than leaving them on disk. This is also why `MANAGE_EXTERNAL_STORAGE` is in the manifest (§5.6) — removing these writes removes the need for that permission.

### 4.16 Logout does not end the session

`module/main/TDS/.../CustomApplicationBase.java:136-140`

```java
public static void clearLoginPayload(){
    getSharedPreferencesManager().edit()
        .remove(Constants.Index.SHARED_PREFERENCE_LOGIN_PAYLOAD).apply();
}
```

The persisted payload is removed but the **static `sLoginPayload` field is not nulled**. Every subsequent `getLoginPayload()` returns the cached object, so the app keeps operating as the logged-out user until the process dies. Worse, `getLoginPayload()` will also re-persist a dummy payload on the next cache miss (§3.1).

**Fix:** `sLoginPayload = null; sConfigurations = null;` in `clearLoginPayload()`, and clear `FormRepository.sInstance` / `FormDatabase.INSTANCE` too so the next login opens the correct per-user database.

### 4.17 Session expiry is validated only on the client, for 180 days

`module/main/TDS/.../activities/LoginActivity.java:47, 160`

```java
if (CustomApplicationBase.getLoginPayload().getExpiry() > SystemUtils.getUnixTs()) { gotoMainMenu(); }
...
SystemUtils.getUnixTs() + 3600 * 24 * 180,   // 180 days, computed on the device
```

The expiry timestamp is computed on the device, stored in plaintext JSON in SharedPreferences, and checked only locally. The token is never revalidated against the server. An enumerator with root (or a restored, edited backup) extends their session indefinitely by editing one number, and a revoked operator keeps working for up to six months.

**Fix:** treat the local expiry as a UX hint only. Validate the token server-side on every sync and on app start when connectivity allows; have the server return 401 and the client force re-login. Shorten the nominal lifetime substantially and store the payload in `EncryptedSharedPreferences`.

### 4.18 Predicate/argument count mismatch produces wrong counts or a crash

`module/builder/FormBuilder/.../core/ViewModelSection.java:437-445` with `utils/FormContextUtil.java:52-75`

```java
// ViewModelSection
String sqlHhCriteria = FormContextUtil.generatePredicate(model, fc) + " AND `status`=?";
if (criteria != null && !criteria.isEmpty()) sqlHhCriteria += " AND " + criteria;
return getFormRepository().getDatabase().getCount(
        model, sqlHhCriteria,
        fc.getPrimaryIdentifier(), String.valueOf(fc.getSecondaryIdentifier()), String.valueOf(1));
```

`generatePredicate` emits **one to four** `?` placeholders depending on which identifier annotations the model carries, but the caller always supplies exactly three arguments.

- Model with a tertiary or quaternary identifier → more placeholders than arguments → the trailing `?` binds as NULL → `status = NULL` never matches → **the count is always 0, with no error**. A section reports "no entries" when entries exist.
- Model with only a primary identifier → more arguments than placeholders → `SQLiteBindOrColumnIndexOutOfRangeException`.

`generatePredicate` also appends `` `null`=? `` when `getPrimaryIdentifierColumn` returns null (line 55-56 has no guard) → `no such column: null`.

**Fix:** delete the `generatePredicate` overloads that return a bare string and use `generatePredicateAndArgs` everywhere, so the predicate and its arguments are always produced together:
```java
Updater.Predicate p = FormContextUtil.generatePredicateAndArgs(model, fc);
p.appendPredicate(" AND `status`=?").addArgs("1");
if (criteria != null && !criteria.isEmpty()) p.appendPredicate(" AND " + criteria);
return db.getCount(model, p.getPredicateAndArgs());
```
Add a null guard for the primary identifier column.

### 4.19 `Updater.Predicate(List<String>)` leaves `args` null

`module/db/Database/.../Updater.java:193-203`

```java
public Predicate(List<String> args){
    this.predicate = new StringBuilder();
    if (args != null && !args.isEmpty() && args.get(0) != null) this.predicate.append(args.get(0));
    if (args != null && args.size() > 1) {
        this.args = new ArrayList<>();        // <- only initialised here
        ...
    }
}
```

For a list of size 0 or 1, `this.args` stays `null`, so `getArgs()` (line 210) and `addArgs()` (line 219) throw NPE. The `String...` constructor initialises it unconditionally; the list constructor does not.

**Fix:** move `this.args = new ArrayList<>();` to the top of the constructor.

### 4.20 Double `endTransaction()` masks the real failure

`module/db/Database/.../ModelBasedDatabaseHelper.java:333-353` (and identically in `replaceOrThrow(Object[]):394-414`, `replace(Object[]):425-445`, `replace(List):447-467`)

```java
db.beginTransaction();
try{
    ...
    db.setTransactionSuccessful();
} catch (SQLException sqlException){
    db.endTransaction();          // first
    throw sqlException;
} finally {
    db.endTransaction();          // second -> IllegalStateException
}
```

On any SQL error, `endTransaction()` is called twice. The second call throws `IllegalStateException: no transaction pending`, which **replaces the original `SQLException`** as it propagates out of the `finally` block. The actual cause of a failed batch insert of survey data is destroyed.

**Fix:** remove the `endTransaction()` from the `catch` block; `finally` already covers it.

### 4.21 `writeFileInternalCache` in APPEND mode truncates the file

`module/utils/Utils/.../FileManager.java:150-167`

```java
FileOutputStream fos = new FileOutputStream(new File(mContext.getCacheDir(), fileName));  // append=false
OutputStreamWriter out = new OutputStreamWriter(fos);
if(mode == Context.MODE_APPEND) { out.append(data); } else { out.write(data); }
```

`new FileOutputStream(File)` truncates. `Writer.append` is just `write`, not a positional operation. So `MODE_APPEND` **destroys the existing content** and writes the new data at offset 0.

Relatedly, every read helper in this class drops line separators — `readFileInternalCache:181-183`, `readFileInternal:238-240`, `readFileString:547-549` all do `sb.append(line)` with no `\n`, so a multi-line file does not round-trip. And `readFileBytes:558-570` performs a **single** `fis.read(bytes)` with no loop, so a large file is silently partially read.

**Fix:**
```java
try (Writer out = new OutputStreamWriter(
        new FileOutputStream(new File(mContext.getCacheDir(), fileName), mode == Context.MODE_APPEND),
        StandardCharsets.UTF_8)) {
    out.write(data);
}
```
For reads, use `Files.readAllBytes` / `readAllLines` semantics or append `System.lineSeparator()`; for `readFileBytes`, loop until EOF or use a `DataInputStream.readFully`.

---

## 5. S3 — Medium

### 5.1 No TLS pinning and no network security configuration — **[verified]** by grep

There is no `networkSecurityConfig` attribute and no `network_security_config.xml` anywhere in the project. Cleartext is blocked only by the `targetSdk >= 28` default. For a government survey carrying respondent PII over field networks, certificate pinning to `tdsapi.pbos.gov.pk` should be considered baseline; without it, a device-local proxy CA or a compromised network intercepts everything. This also makes §4.13 reachable.

`module/main/TDS/.../Constants.java:6-7` also carries a commented-out internal endpoint:
```java
public static final String WEB_API_HOST = "https://tdsapi.pbos.gov.pk/api_lfs/";
//  public static final String WEB_API_HOST = "http://10.231.85.66/TDS_API/";
```
The commented line is cleartext to an internal IP; if anyone uncomments it for testing it will now silently fail under the `targetSdk 36` cleartext default, which will look like a server outage.

**Fix:** add a `network_security_config.xml` with pin sets (plus a backup pin and an expiry), reference it from the app manifest, and move the host into a build-type `resValue`/`buildConfigField` rather than a commented-out constant.

### 5.2 Hardcoded shared secret in a public repository

**Status (2026-12-16): deferred by the user.** The server does not check `integrityCheck` (device only). Plan made (key from `local.properties` through `TdsConfig`, old key accepted for old rows and backups) but not done; see DECISIONS 2026-12-16.

`module/utils/Utils/.../Constants.java:9`
```java
public static final String INTEGRITY_CHECK_KEY = "<redacted: 14-character literal>";
```

A string literal in a library published at `https://github.com/MuhZubairAli/TDS-Utils`. Any secret in an APK is recoverable, and with `minifyEnabled false` (§5.5) it is recoverable with `strings`. Combined with `SystemUtils.MD5(String, String salt):92-94`, this looks like it is used for integrity signing — in which case the integrity check provides no security against anyone who has read the repository.

**Fix:** move integrity verification server-side, or use an HMAC with a per-device key provisioned at enrolment and stored in the Android Keystore. Rotate this value.

### 5.3 MD5 used for hashing

`module/utils/Utils/.../SystemUtils.java:77-94`
```java
public static String MD5(String str) { ... MessageDigest.getInstance("MD5") ... }
public static String MD5(String str, String salt) { return MD5(str.concat(salt)); }
```
MD5 is collision-broken and unsuitable for integrity or authentication. The salted overload suggests credential or payload hashing.

**Fix:** `SHA-256` for integrity, `Mac.getInstance("HmacSHA256")` for authenticated integrity, and a memory-hard KDF (Argon2/scrypt/PBKDF2) if any password derivation is involved. Keep an MD5 helper only if the server protocol demands it, and rename it to make the non-security use explicit.

### 5.4 Leaked Mapbox access token committed to a public repository — **resolved 2026-12-15 (Mapbox removed)**

**Status:** TDS does not use Mapbox (user, 2026-12-15). The commented token lines were removed from the GeoMap manifest and
the Mapbox tile source from `CustomMapUtils` (without offline map files the map now uses osmdroid's default online
tiles). The token is still in the git history of the public GeoMap repository: revoking it in the Mapbox account (if
the account still exists) is enough; purging history is not needed for an unused public `pk.` token.


`module/geo/GeoMap/src/main/AndroidManifest.xml:12`
```xml
<!-- <meta-data android:name="MAPBOX_ACCESS_TOKEN" android:value="pk.<redacted>" /> -->
```
Commented out in the current code, but present in the git history of the public `TDS-GeoMap` repository. It is a `pk.` public token so the impact is limited to quota abuse and billing, not account takeover.

**Fix:** rotate the token in the Mapbox dashboard, delete the line, and purge it from git history (`git filter-repo --replace-text`) if the repository stays public. Add a secret scanner (`gitleaks`, or GitHub push protection) to CI.

### 5.5 No code shrinking or obfuscation in any release build, and the reflective ORM has no keep rules

`app/build.gradle:22-28`, and `minifyEnabled false` in all five library modules.
```groovy
buildTypes { release { optimization { enable false } } }
```

Two coupled problems:

1. **Nothing is minified or obfuscated.** The APK ships full class, method and field names, every SQL string, the API host and the hardcoded secret — a complete map for anyone reverse-engineering or tampering with the app. There is also no `signingConfig`, so release builds are unsigned.
2. **`module/db/Database/consumer-rules.pro` is empty** — **[verified]**, 0 bytes. The ORM derives table names from `Class.getSimpleName()` and column names from `Field.getName()`. If anyone ever enables R8, R8 will rename them, and the app will create tables named `a` with columns `a`, `b`, `c`, then fail to read any existing database. `FormBuilder` and `TDS` each ship partial keep rules for their own `models` packages, but the module that actually performs the reflection ships none.

This is a landmine: the correct security hardening (enable R8) currently causes total data loss.

**Fix:** write the keep rules **first**, then enable minification.
```proguard
# module/db/Database/consumer-rules.pro
-keepclassmembers,allowobfuscation class * {
    @pk.gov.pbs.database.schema.generator.annotations.** <fields>;
}
-keepnames class * extends pk.gov.pbs.formbuilder.models.Table
-keepclassmembernames class * extends pk.gov.pbs.formbuilder.models.Table { <fields>; }
# activities referenced from android:onClick
-keepclassmembers class * extends android.app.Activity {
    public void *(android.view.View);
}
```
Then set `minifyEnabled true` + `shrinkResources true` on release, add a `signingConfig`, and verify a full collect-sync-backup-restore cycle on a minified build before shipping. §7.2 removes the need for most of this by eliminating the reflection.

### 5.6 A utility library dictates 19 permissions for every consuming app

`module/utils/Utils/src/main/AndroidManifest.xml:5-26` — **[verified]** lint `ScopedStorage`

```xml
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" android:minSdkVersion="30" />
<uses-permission android:name="android.permission.ACCESS_BACKGROUND_LOCATION" />
<uses-permission android:name="android.permission.READ_PHONE_STATE" />
<uses-permission android:name="android.permission.READ_PRIVILEGED_PHONE_STATE"
    tools:ignore="ProtectedPermissions" />
```

Manifest merging means every app built on `Utils` inherits all of them, whether or not it uses the corresponding feature. Specific problems:

- **`MANAGE_EXTERNAL_STORAGE`** grants access to *all* files on the device. It is restricted by Play policy to file managers and similar, and it maximises the blast radius of a lost or compromised tablet. It exists only because of the public-storage logging in §4.15 and the public map directory in §5.13.
- **`READ_PRIVILEGED_PHONE_STATE`** is `signature|privileged` and will never be granted to a normal app. The `tools:ignore="ProtectedPermissions"` suppresses the warning rather than addressing it.
- **`READ_PHONE_STATE`** is requested for `SystemUtils.getDeviceID()`, which cannot work on API 29+ (§5.7). `CustomActivity.initialize():183` adds it to the prompt list for *every* activity.
- **`ACCESS_BACKGROUND_LOCATION`** triggers the most intrusive Android permission flow and is only needed if location must be tracked while the app is backgrounded.

This is an architectural inversion: a library deciding the host app's privacy posture.

**Fix:** declare in `Utils` only what `Utils` code cannot function without, and document the rest as "the consuming app must declare these if it uses feature X". Remove `MANAGE_EXTERNAL_STORAGE` and `READ_PRIVILEGED_PHONE_STATE` entirely. Drop `READ_PHONE_STATE` along with §5.7. Use `tools:node="remove"` in the app manifest as an interim mitigation.

### 5.7 Device identification is silently broken

`module/utils/Utils/.../SystemUtils.java:37-51, 120-145`

```java
if (context.checkSelfPermission(READ_PHONE_STATE) == PERMISSION_GRANTED)
    return telephonyManager.getDeviceId();     // IMEI
...
return "";
```

`TelephonyManager.getDeviceId()` has been unavailable to non-privileged apps since **Android 10 (API 29)**; it throws `SecurityException`. The app's `minSdk` is 29, so this method **always returns `""`** on every supported device. `getMacAddress():120-145` is equally dead: MAC randomisation makes `getHardwareAddress()` return `null` or a placeholder, and when it returns `null` the code shows a Toast and then **falls through into `for (byte b : macBytes)` → NPE** at line 132.

`SyncScheduler.notifyVersionUpdate():367-369` transmits both fields, so server-side device tracking receives an empty device id and a null MAC. If device identity is used to attribute collected data to a tablet, that attribution does not exist.

**Fix:** use a privacy-respecting app-scoped identifier generated at first run and stored in app-private storage (or `Settings.Secure.ANDROID_ID`, which is per-app-signing-key and per-user on API 26+). Delete `getDeviceID` and `getMacAddress`, and drop `READ_PHONE_STATE`.

> **Status 2026-11-11: partly fixed.** The app now sends the IMEI (`getImei()`, field `DeviceId`) and `Settings.Secure.ANDROID_ID` (`getAndroidId()`, new field `AndroidId`) side by side (see DECISIONS.md); the IMEI call no longer throws. Still open: `getMacAddress()`, the `READ_PHONE_STATE` prompt (still needed for the IMEI), the server side of `AndroidId`, and confirming the IMEI on the target devices.

### 5.8 Activity and service leaked on every screen because the unbind path is unreachable

`module/utils/Utils/.../CustomActivity.java:599-609`

```java
protected void unbindLocationService(){
    if(mLocationService != null) {
        if (GPS_PROVIDER_ACCESS.isOrderedBroadcast()) {       // <- gate
            GPS_PROVIDER_ACCESS.clearAbortBroadcast();
            unregisterReceiver(GPS_PROVIDER_ACCESS);
        }
        if (mLocationService != null && mLocationServiceConnection != null)
            unbindService(mLocationServiceConnection);        // <- also inside the gate
    }
}
```

`BroadcastReceiver.isOrderedBroadcast()` is only valid **inside `onReceive()`**; called at any other time it throws `IllegalStateException` ("This BroadcastReceiver was not launched from a broadcast"). Called from `onDestroy` (line 103-105), it therefore either throws or is false — and either way **neither `unregisterReceiver` nor `unbindService` runs**.

Result, on every `CustomActivity` destroy: an `IntentReceiverLeaked` for `GPS_PROVIDER_ACCESS` (registered in `initialize():306-311`), an `Activity has leaked ServiceConnection` warning, and the Activity itself retained by the `ServiceConnection`. Over a long field session — dozens of sections and members — this accumulates.

`onDestroy` compounds it by only calling `unbindLocationService()` when `LocationService.isRunning()`, so if the service died the activity never unbinds at all.

**Fix:**
```java
@Override
protected void onDestroy() {
    if (GPS_PROVIDER_ACCESS != null) {
        try { unregisterReceiver(GPS_PROVIDER_ACCESS); } catch (IllegalArgumentException ignored) {}
        GPS_PROVIDER_ACCESS = null;
    }
    if (mLocationServiceConnection != null) {
        try { unbindService(mLocationServiceConnection); } catch (IllegalArgumentException ignored) {}
        mLocationServiceConnection = null;
    }
    mLocationService = null;
    super.onDestroy();
}
```

### 5.9 `DateInput` holds a `DatePickerDialog` in a static field

`module/builder/FormBuilder/.../inputs/singular/DateInput.java:31`
```java
protected static DatePickerDialog datePickerDialog;
```
A `Dialog` holds its `Context`, which is the Activity. A static reference therefore **retains the Activity for the entire process lifetime**. It is also shared across all `DateInput` instances, so opening a date picker in a new section reuses a dialog bound to a destroyed window → `WindowManager$BadTokenException`.

**Fix:** make it an instance field, dismiss and null it in the input's teardown, or use `MaterialDatePicker` in a `DialogFragment` so the framework manages the lifecycle.

### 5.10 Global mutable flags steer form navigation

`module/builder/FormBuilder/.../inputs/grouped/GroupInputRBI.java:19-21` and `adapters/QuestionnaireAdapter.java:34`
```java
private static boolean isAskNextCallScheduled = false;
public  static boolean IGNORE_CLEAR_CHECK_ALL = false;
public  static boolean IGNORE_ASK_NEXT_QUESTION_CALL = false;
...
public static short FORCE_ASK_NEXT = 0;
```
Process-wide mutable state controlling question navigation and clearing behaviour, publicly writable and not thread-safe. If any code path sets a flag and an exception skips the reset — very likely given §2.2 — **every subsequent question in the process behaves incorrectly**, including in unrelated sections. This class of bug presents as "the form skipped a question and I can't reproduce it".

`meta/ErrorStatementProvider.java:18-21` has a related problem: `static` maps and a `static int errorIndex` that accumulate for the process lifetime and are never cleared between forms, so memory grows monotonically and generated error codes differ between runs.

**Fix:** move this state onto the `QuestionnaireManager` or `ViewModelSection` instance that owns the section, so its lifetime matches the form's.

### 5.11 Cursors are closed outside `try`/`finally` throughout the ORM

`module/db/Database/.../ModelBasedDatabaseHelper.java` — roughly fifteen query methods follow the shape:
```java
Cursor c = getReadableDatabase().rawQuery(rawSql, selectionArgs);
if (c.moveToFirst()){ ... }
c.close();
```
Any exception between `rawQuery` and `close()` leaks the cursor. Specific confirmed cases:
- `queryRowsMappedAsArrayRawSQL():996-998` throws `NoSuchFieldException` **before** `close()`.
- `queryRowsMappedWithRawSQL():1036-1040` throws at two points before `close()`.
- `ModelBasedRepository.selectColMultiAs():86-101` closes the cursor **only inside the `moveToFirst()` branch** — so every empty result set leaks a cursor, and the method returns `null` instead of an empty list.

Leaked cursors produce `Finalizing a Cursor that has not been deactivated or closed` and eventually exhaust the SQLite connection's cursor budget.

**Fix:** `try (Cursor c = ...) { ... }` everywhere — `Cursor` is `Closeable` and the modules compile at Java 8+.

### 5.12 `DbRow` passes unchecked `getColumnIndex()` results — **[verified]**, 12 lint errors

`module/db/Database/.../DbRow.java:20, 26, 33, 39, 46, 52, 59, 65, 72, 78, 85, 91`
```java
public int getInt(String column){ return mCursor.getInt(mCursor.getColumnIndex(column)); }
```
`getColumnIndex` returns `-1` for a missing column; `getInt(-1)` throws `CursorIndexOutOfBoundsException`. Every string-keyed accessor in the class has this defect, including the `*OrNull` variants where `isNull(-1)` throws first. `ZipDownloadManager.java:52` has the same issue.

`DbRow.getBoolean():81-86` additionally reads booleans as `getInt(...) == 1`, which combines with §3.7 to always yield `false`.

**Fix:**
```java
private int requireColumn(String column){
    int i = mCursor.getColumnIndex(column);
    if (i == -1) throw new ColumnNotFound("No column '" + column + "' in result");
    return i;
}
```
or use `getColumnIndexOrThrow`, which produces a clear message for free.

### 5.13 Offline map archives are loaded from world-writable public storage

`module/geo/GeoMap/.../utils/CustomMapUtils.java:101, 173`
```java
File f = new File(Environment.getExternalStorageDirectory().getAbsolutePath() + "/osmdroid/");
```
Every file with a registered archive extension in this public directory is fed to `OfflineTileProvider`, which parses it as MBTiles/SQLite or a zip archive. Two consequences:

- **Untrusted binary parsing.** Any app with storage access, or the enumerator with a file manager, can place a crafted archive there.
- **Boundary integrity.** The offline maps define the block boundaries the enumerator is supposed to stay inside (`LocationUtils.isPointInPolygon`). An enumerator who swaps the archive can make any location appear to be inside their assigned block.

**Fix:** load map archives from `context.getExternalFilesDir("osmdroid")` (app-scoped, not world-writable), and verify a signature or checksum against a server-provided manifest before use.

### 5.14 Server stack traces are shown to the user

`module/main/TDS/.../services/SyncScheduler.java:163, 350, 383` and `activities/LoginActivity.java:194, 201`
```java
Toast.makeText(SyncScheduler.this,
        response.message + (CustomApplicationBase.isDeveloperMode() ? " || " + response.backtrace : ""),
        Toast.LENGTH_LONG).show();
...
mUXToolkit.alert("Failed to login",
        "Request rejected by server. err: " + response.message + " <br /> " + response.backtrace);
```
Because `isDeveloperMode()` is always true, server backtraces appear in Toasts. The login dialog shows `response.backtrace` **unconditionally**. Server stack traces typically disclose file paths, framework versions, table names and query fragments — a useful map for an attacker holding the tablet.

**Fix:** never render `backtrace` in the UI. Show a correlation id and log the detail privately.

### 5.15 osmdroid views are never detached, and no user agent is set

`module/geo/GeoMap/.../views/*.java`, `SampleGeoMapActivity.java:96-97` — **[verified]** by grep: no `onDetach` and no `setUserAgentValue` anywhere in the module.

- osmdroid explicitly requires `MapView.onDetach()` in `onDestroy` to release its tile provider threads and bitmap cache. Nothing in `GeoMap` or `TDS` calls it, so **every map screen leaks the tile cache and its worker threads**. Map tile caches are among the largest allocations in the app.
- `Configuration.getInstance().setUserAgentValue(...)` is never called, and `CustomMapUtils.setupMap():91` sets `setUseDataConnection(true)`. osmdroid's default user agent is rejected by the OpenStreetMap tile servers under their usage policy — expect HTTP 429/403 and potential blocking of the app's traffic. It also sends the surveyed coordinates to a third-party tile server.
- `SampleGeoMapActivity.java:92` registers a receiver with **no matching `unregisterReceiver`** — another per-screen receiver leak.

**Fix:** call `mapView.onDetach()` in `onDestroy` (and `onPause`/`onResume` for the location overlay); set a proper user agent at Application start; prefer bundled offline tiles over network tiles for field use; unregister the receiver.

### 5.16 `doEmpty` ignores its parameter and recurses infinitely

`module/utils/Utils/.../FileManager.java:822-833`
```java
private boolean doEmpty(File fileToEmpty){
    File[] children = file.listFiles();        // <- `file`, the outer field, not the parameter
    if (children != null) {
        for (File child : children) {
            if (child.isDirectory()) doEmpty(child);   // re-lists the root every time
            if(!child.delete()) return false;
        }
    }
    return true;
}
```
The parameter is shadowed by the enclosing instance field. `doEmpty(child)` re-lists the root directory, finds the same subdirectory, and recurses again — **unbounded recursion → `StackOverflowError`** whenever the directory contains any subdirectory. `child.delete()` also fails on a non-empty directory, so `empty()` and `emptyAndDelete()` do not work.

**Fix:** use the parameter (`fileToEmpty.listFiles()`), recurse depth-first, and delete children before the directory. Consider `Files.walkFileTree` with a delete visitor.

### 5.17 One-time location callbacks are never removed, and indices go stale

`module/utils/Utils/.../location/LocationService.java:428-444, 524-531`
```java
public void addLocationChangedOTC(String index, ILocationChangeCallback otc){
    mListOTCs.add(otc);
    mMapOTCs.put(index, mListOTCs.size()-1);       // stores a positional index
}
public void removeLocationChangedOTC(String index) {
    if (mMapOTCs != null && mMapOTCs.containsKey(index)) {
        mListOTCs.remove(mMapOTCs.get(index));     // Integer -> binds List.remove(Object)
```
Two compounding bugs:
1. `mMapOTCs.get(index)` returns an `Integer`, so Java resolves **`List.remove(Object)`**, not `remove(int)`. It searches the list for that `Integer` object, never finds it, and **removes nothing** — `removeLocationChangedOTC` is a silent no-op. Callbacks (which capture Activities and Question objects) accumulate for the service's lifetime.
2. Even with the right overload, `onLocationChanged:529` calls `mListOTCs.clear()`, so every stored index is immediately stale and would remove the wrong callback.

`mListOTCs` and `mMapOTCs` are also unsynchronised while being mutated from the location callback thread and read from the UI thread (`ConcurrentModificationException`), and a callback registered between the `post()` and the `run()` at lines 525-530 is **cleared without ever being invoked** — a silently dropped location fix.

`CustomActivity.checkLocationAndRunCallback():684, 704, 712` relies on `removeLocationChangedOTC("location_request")` working. It does not.

**Fix:** key the registry off the identifier alone:
```java
private final Map<String, ILocationChangeCallback> mOTCs = new ConcurrentHashMap<>();
public void addLocationChangedOTC(String key, ILocationChangeCallback otc){ mOTCs.put(key, otc); }
public void removeLocationChangedOTC(String key){ mOTCs.remove(key); }
// on fix: snapshot, clear, then invoke — so callbacks added during dispatch survive
Map<String, ILocationChangeCallback> batch = new HashMap<>(mOTCs);
mOTCs.keySet().removeAll(batch.keySet());
for (ILocationChangeCallback cb : batch.values()) handler.post(() -> cb.onLocationChange(location));
```

### 5.18 `LocationServiceBinder` holds its callback list weakly, and NPEs on unbind

`module/utils/Utils/.../location/LocationService.java:458-479`
```java
private WeakReference<List<ILocationChangeCallback>> mCallbacks;
private List<ILocationChangeCallback> getLocationChangeCallbacks() { return mCallbacks.get(); }
```
Holding the **list** weakly (rather than the Activity) means that if the caller does not keep a strong reference the list is collected and callbacks silently stop firing, with no error. And `onUnbind():448` calls `mBinder.getLocationChangeCallbacks().clear()` with no null check — when `setLocationChangeCallbacks` was never called, `mCallbacks` is `null` → **NPE on unbind**.

**Fix:** hold the list strongly and clear it in `onUnbind`; guard the accessor.

### 5.19 `setActivityTitle` always dereferences a possibly-null ActionBar

`module/utils/Utils/.../CustomActivity.java:426-438`
```java
if(actionBar != null){
    ...
}{                                                    // <- stray block; `else` was intended
    Objects.requireNonNull(getSupportActionBar()).setTitle(title);
}
```
The `}{` is a bare block, not an `else`. So the second branch runs unconditionally. In any activity without a support ActionBar — including every `ActivitySection`, since `ActivitySection.onCreate:73` calls `hideActionBar()` which sets `actionBar = null` — `requireNonNull` throws **NPE**.

**Fix:** insert the missing `else`, and prefer a null check over `requireNonNull` for an optional UI element.

### 5.20 A missing `finish()` leaves the section activity running with null collaborators

`module/builder/FormBuilder/.../core/ActivitySection.java:112-115, 156-161`
```java
if (fc == null || fc.getSection() != getSectionNumber()){
    mUXToolkit.alert("Invalid Form Context, ...");
    return;                                        // no finish()
}
```
`onCreate` returns early but the Activity is not finished, so `onPostCreate` still runs:
```java
protected void onPostCreate(Bundle savedInstanceState) {
    super.onPostCreate(savedInstanceState);
    setupToolboxUI();
    determineCourseOfAction();                     // mViewModel, mMap, mQuestionnaireManager are null
}
```
→ NPE immediately after the alert. The enumerator sees an error dialog followed by the app vanishing (§2.3).

**Fix:** `finish(); return;` — and guard `onPostCreate` on an initialised flag.

### 5.21 Serializable models are deserialized from Intents into exported activities

`module/builder/FormBuilder/.../core/ActivitySection.java:101-104`
```java
FormContext fc = (FormContext) getIntent().getSerializableExtra(Constants.Index.INTENT_EXTRA_FORM_CONTEXT);
PrimaryModel resumeSection = (PrimaryModel) getIntent().getSerializableExtra(Constants.Index.INTENT_EXTRA_SECTION_RESUME_MODEL);
```
Java serialization of caller-supplied objects straight into the form and database layer. `app/src/main/AndroidManifest.xml:22-25` declares every section activity `android:exported="true"`, so in the example integration **any app can launch a section with a crafted `FormContext`** — injecting arbitrary household/member identifiers so that rows are written against another household — or with a malformed payload, causing `BadParcelableException`/`ClassNotFoundException`. `getSerializableExtra(String)` is also deprecated on API 33+.

The framework does not document an export policy, and the reference app sets the wrong precedent.

**Fix:** `android:exported="false"` on every section activity in the example and in the framework's guidance; pass a small opaque identifier (a row id) instead of a serialized model and re-read the model from the database; use the typed `getSerializableExtra(String, Class)` on API 33+; validate every identifier against the operator's block assignments before use.

### 5.22 `SharedPreferences` writes use `commit()` on the calling thread

`module/utils/Utils/.../Application.java:37-63`
```java
public static boolean setGlobalInt(String pref, int value){
    return getSharedPreferencesManager().edit().putInt(pref, value).commit();
}
```
`commit()` performs a synchronous disk write. These helpers are called from UI code paths, so each one is a main-thread fsync — jank, and an ANR when storage is busy. `apply()` is the correct choice unless the return value is genuinely needed.

The same class has a **broken double-checked lock** at lines 27-35: the null check is outside the `synchronized` block and `mSharedPreferences` is not `volatile`, so another thread can observe a partially published reference. It also returns `null` when `INSTANCE` is null, which NPEs every `getGlobalX` caller.

`Application.INSTANCE` is assigned in the **constructor** (lines 8-11), before `attachBaseContext`, so any early `getInstance().getSharedPreferences(...)` throws.

**Fix:** `apply()` throughout; assign `INSTANCE` in `onCreate()`; either make the field `volatile` or simply initialise it eagerly in `onCreate` (`Context.getSharedPreferences` is already cached by the framework, so the lazy singleton buys nothing).

### 5.23 Repository singletons are unsynchronised and share static database references

`module/main/TDS/.../database/FormRepository.java:19-43`, `module/builder/FormBuilder/.../database/FormBuilderRepository.java:217, 233-237`
```java
private static FormRepository sInstance;
private static FormDatabase   mFormDatabase;      // static, not per-instance
...
public static FormRepository getInstance(Application context){
    if (sInstance == null) sInstance = new FormRepository(...);   // not synchronized
    if (!sInstance.getDatabase().getDatabaseName().equalsIgnoreCase(
            FormDatabase.deriveDatabaseName(CustomApplicationBase.getLoginPayload(), ...))) {
        sInstance.getDatabase().close();                          // closes a shared db
        sInstance = new FormRepository(...);
    }
```
- Neither `getInstance` is `synchronized` (the `FormDatabase`/`FormBuilderDatabase` ones are), so concurrent calls from the 4-thread DB pool can create duplicate repositories and DAO sets.
- `mFormDatabase` is `static`, so constructing a second repository **rebinds the database for the first one**, silently changing which file existing DAO holders write to.
- `getDatabase().close()` is called on a database that other threads may be querying → `IllegalStateException: attempt to re-open an already-closed object` or a crash mid-query.
- `deriveDatabaseName(getLoginPayload(), …)` NPEs when not logged in (§3.12).

`ModelBasedRepository.java:20` has the same shape: `private static WeakReference<Application> mContext` is shared by **all** repository subclasses, so the last one constructed wins.

**Fix:** `synchronized` on both `getInstance` methods; make the database field an instance field; never close a shared database from a getter — instead, invalidate the singletons explicitly on logout and let the old handle be garbage collected.

### 5.24 The async database API is used synchronously from the UI thread

`module/db/Database/.../DatabaseUtils.java:330-339` and its 25 call sites — **[verified]** by grep
```java
public static <T> T getFutureValue(Future<T> future){
    try{ return future.get(); }                   // blocks the calling thread
    ...
}
```
`ModelBasedRepository` submits work to a fixed 4-thread pool and returns `Future`s, which reads like a sound async design. But 25 call sites immediately call `getFutureValue(...)`, converting it straight back to a blocking call — `OptionDao` (8), `UtilsDao` (5), `AnnexDao` (3), `LoginDao` (2), `HouseholdMemberDao` (2), `FormBuilderUtilsDao` (2), `ViewModelSection.getSectionEntryByFormContext():511`, `SpecifiableSelectable`.

`ViewModelSection.getSectionEntryByFormContext` is called from `ActivitySection.onCreate:128`, so **section startup blocks the main thread on a database query** — with thread-handoff overhead on top of a plain synchronous call. And because the pool is fixed at 4, any nested use (a pooled task that itself calls `getFutureValue`) can exhaust the pool and **deadlock**.

There is also no `WAL` mode and no `synchronous` tuning, while 4 threads contend for writes on one SQLite connection.

**Fix:** pick one model and hold it. Either (a) synchronous DAO methods plus explicit `ViewModel`/coroutine/executor boundaries at the call site — simplest and most honest — or (b) genuinely async with callbacks/`LiveData` and no `Future.get()` anywhere. Also `setWriteAheadLoggingEnabled(true)` on the helper, and use a single-threaded executor for writes with a small pool for reads. Add a `StrictMode` `detectDiskRead/Write` penalty in debug builds; it will find these immediately.

### 5.25 Unbounded SharedPreferences growth, one key per household

`module/main/TDS/.../services/SyncScheduler.java:223-227`
```java
CustomApplicationBase.getSharedPreferencesManager().edit()
        .putInt("reported_" + hhno + "@" + pcode, 1).apply();
```
A new preference key per household, forever. SharedPreferences is a single XML file **fully parsed into memory on first access and held there** for the process lifetime. After a few thousand households this measurably slows startup and holds memory permanently.

**Fix:** store this flag as a column on the household row, or in a small dedicated table with the rest of the sync state.

### 5.26 A blocking-stream upload with two full in-memory copies, plus whole-table loads

`module/builder/FormBuilder/.../database/FormBuilderDatabase.java:170-190`, `SyncScheduler.java:136, 196, 324, 377`
```java
List<?> data = queryRows(model, criteria);       // every row of every table, reflectively instantiated
...
StaticUtils.getSimpleGson().toJson(hhData).getBytes(StandardCharsets.UTF_8)
```
`getAllData` materialises every row of every main table as reflectively constructed objects. Gson then renders that to a `String`, and `.getBytes()` makes a second full copy — three concurrent representations of the same dataset before a byte is sent. On a tablet with a large `Option`/`Annexure` set this is the most likely `OutOfMemoryError` in the app.

**Fix:** stream. Page the query with `LIMIT`/`OFFSET` or a cursor and write directly into the request body with `Gson.newJsonWriter(Writer)`; use OkHttp's streaming `RequestBody` so nothing is fully buffered. Sync in batches with per-batch acknowledgement, which also makes §4.4's retry story tractable.

---

## 6. S4 — Low

Grouped for brevity; all verified by reading or by lint.

**Compatibility and future-proofing**

| # | Item | Location |
|---|---|---|
| 6.1 | `AsyncTask` (deprecated API 30) is the entire async story for `DatabaseOperationExecutor`. Its serial executor also serialises all DB operations, and there is no cancellation on Activity destroy, so `onPostExecute` can touch destroyed views. | `Database/.../DatabaseOperationExecutor.java:98` |
| 6.2 | `IDatabaseOperation.preExecute()` and `onProgressUpdate()` are declared but **never wired** to `onPreExecute`/`onProgressUpdate` — implementing them silently does nothing. | `Database/.../IDatabaseOperation.java:117-123` vs `DatabaseOperationExecutor.java:104-112` |
| 6.3 | `setSystemUiVisibility` (deprecated API 30) instead of `WindowInsetsController`; the re-hide `postDelayed` also survives Activity destruction. | `Utils/.../CustomActivity.java:482-497` |
| 6.4 | `getActiveNetworkInfo()` deprecated API 29 and unreliable. | `Utils/.../SystemUtils.java:29-34` |
| 6.5 | `getDefaultDisplay()` deprecated API 30, wrong in multi-window. | `Utils/.../StaticUtils.java:129-137` |
| 6.6 | `Environment.getExternalStorageDirectory()` deprecated API 29 — the root cause of the `MANAGE_EXTERNAL_STORAGE` dependency. | `Utils/.../ExceptionReporter.java:41`, `FileManager.java:294`, `CustomMapUtils.java:101, 173` |
| 6.7 | `Html.fromHtml(String)` deprecated API 24; also renders HTML from strings that can originate server-side. | `Utils/.../CustomActivity.java:428`, `TextUtils.java:179` |
| 6.8 | `scaledDensity` deprecated API 34. | `Utils/.../SystemUtils.java:115-118` |
| 6.9 | `(Mode) bundle.getSerializable(key)` — use the typed `getSerializable(key, Class)` on API 33+. | `Utils/.../LocationService.java:164` |
| 6.10 | `lifecycle-extensions:2.2.0` was **deprecated in 2019 and removed**; it should not be in a new build. `appcompat 1.3.1` (2021) alongside `material 1.13.0` is a version skew that causes runtime failures — Material 1.13 expects AppCompat 1.7+. `osmdroid 6.1.11` is several years old. | `FormBuilder/build.gradle:49`, `Utils/build.gradle:29-30`, `GeoMap/build.gradle:32` |
| 6.11 | `minSdk`/`targetSdk`/`compileSdk`/Java level all differ across modules: app `minSdk 29 / target 36 / compile 36.1 / Java 11`; libraries `minSdk 24-26 / target 33 / compile 35 / Java 8` (TDS and the schema module use Java 11). Library `targetSdk` is ignored at runtime, so library code written against API 33 behaviour runs under API 36 rules — which is exactly how §4.2 and §4.3 arose. | all `build.gradle` |
| 6.12 | Three JitPack dependencies are pinned to **mutable GitHub tags** (`AsynctaskCoffee/AndroidOfflineMapLibrary:v1`, `MKergall:osmbonuspack:6.8.0`, `ybq:Android-SpinKit:1.4.0`) with no dependency verification and no lockfile. Builds are not reproducible and a moved tag changes your APK. | `GeoMap/build.gradle:30-37` |
| 6.13 | Fixed screen orientation is ignored from Android 16 — relevant for a tablet app. **[verified]** lint. | `FormBuilder/res/layout/activity_section_survey.xml:8` |
| 6.14 | Legacy `package="…"` attribute in library manifests (removed in AGP 8+); `android:requestLegacyExternalStorage="true"` (ignored on API 30+); `versionCode`/`versionName` and `versionNameSuffix` declared in library modules where they have no effect. | `FormBuilder`/`GeoMap` manifests and `build.gradle` |
| 6.15 | `GeoMap` declares `ACCESS_FINE_LOCATION` without `ACCESS_COARSE_LOCATION` — on API 31+ a fine-only request is rejected. **[verified]** lint error `CoarseFineLocation`. Masked in the example only because `Utils` declares both and manifests merge. | `GeoMap/src/main/AndroidManifest.xml:5` |

**Correctness and hygiene**

| # | Item | Location |
|---|---|---|
| 6.16 | `delete(Class, String...)` falls through to an unconditional `execSql(sql)` after the argument branch has already executed — the statement runs twice (and with unbound `?` on the second pass). | `Database/.../ModelBasedDatabaseHelper.java:493-507` |
| 6.17 | `queryRowsFromWith` copies selection arguments from index 1 instead of index 2, so the **predicate itself is passed as the first selection argument**. | `Database/.../ModelBasedDatabaseHelper.java:671-685` |
| 6.18 | `getAllFields` returns fields from a `HashMap`, so **column order is not declaration order** and is not guaranteed stable. It also includes `static`, `final`, `transient` and synthetic fields as columns, and ignores `@SrvExclude`. Meanwhile `getPrimaryKeyField`, `getAllColumnNames` and `getUniqueKeyFields` use `model.getFields()` (public only), so a **private `@PrimaryKey` field becomes a column but is not recognised as the primary key**. | `Database/.../DatabaseUtils.java:22-126` |
| 6.19 | `SqlGenerator` uses `deleteCharAt(lastIndexOf(","))` in three places, which searches the **whole** builder. An `@SrvDataType("[DECIMAL](10,2)")` on the last column corrupts it to `[DECIMAL](102)`. | `SqlGenerator.java:199, 217, 227` |
| 6.20 | `SqlGenerator` skips private fields as columns (line 134) but still adds them to unique constraints (line 168) → a constraint on a non-existent column. Because the Android side *does* create columns for private fields, the device schema and the generated server schema **diverge**. | `SqlGenerator.java:124-182` |
| 6.21 | Unknown Java types fall through to `[BINARY]` (i.e. `BINARY(1)` in T-SQL — silent truncation), and every string becomes `[VARCHAR](256)` regardless of content, truncating long free-text answers on ingest. `enCap()` does not escape `]`. | `SqlGenerator.java:58-100` |
| 6.22 | `ColumnNotFound extends NoSuchFieldError` — an `Error`, not an `Exception`. It bypasses every `catch (Exception)` in the framework, and it retains a `Cursor` reference inside a throwable. | `Database/.../exceptions/ColumnNotFound.java:264` |
| 6.23 | `SystemUtils.findField` matches with `equalsIgnoreCase`, so `id` can bind to `ID` — dangerous in a reflection-driven ORM. `getValueFromFieldPath` skips `parts[0]` and assumes every field is `static` (`field.get(null)`). | `Utils/.../SystemUtils.java:185-219` |
| 6.24 | `NullSafe.equals(Number, Number)` compares via `doubleValue()`, losing precision above 2^53; `NullSafe.equals(String, String)` is silently case-**insensitive** (so option code `A` equals `a`); `contentEquals` compares `toString()`, so `1` ≠ `1.0`; `multiply(Null.Ignore, …)` over all-null inputs returns `0`, turning "unanswered" into zero. | `Utils/.../NullSafe.java:147-241` |
| 6.25 | `ValueStore` overrides neither `equals()` nor `hashCode()`, only bespoke `equalsIgnoreCase`/`nullSafeEquals`. Any use in a `HashMap`/`HashSet` or with `Objects.equals` falls back to identity comparison. The `nullSafeEquals(Integer/Short/Float/Double)` variants call `parseX` with no guard, so a skip rule comparing a text answer to a number throws. `isEmpty()` NPEs when the value is null, which its own comment documents as intended. | `FormBuilder/.../utils/ValueStore.java:226-290` |
| 6.26 | `tryCastToInt`/`tryCastToLong` strip non-digits, so `"-5"` silently becomes `5` (sign lost) and `"1,234"` becomes `1`. Wrong numbers rather than a reported error. | `FormBuilder/.../utils/ValueStore.java:131-214` |
| 6.27 | `getFileInternal`, `getFileInternalCache`, `getFileExternalPrivateCache` and `getFileExternalPublic` report an `IllegalArgumentException` via `ExceptionReporter.handle(...)` and then **continue**, relying on `assert` (a no-op on Android) before indexing the array → `ArrayIndexOutOfBoundsException`. `buildPath` performs no `..` validation, so the varargs API is itself a path-traversal surface. `getRootExternalPrivateCache` dereferences elements of `getExternalCacheDirs()` that can be null. `FileOperator`/`DirectoryOperator` reach `FileManager.instance` without initialising it, so `FileManager.file(f).append(...)` NPEs — which is exactly how `ExceptionReporter` uses it. | `Utils/.../FileManager.java:281-440, 674-726` |
| 6.28 | The Volley `RetryPolicy` reports `getCurrentRetryCount() == 3` but `retry()` **always rethrows**, so nothing is ever retried. Transient field-network failures fail on the first attempt while looking as though three attempts were made. | `Utils/.../web/GsonWebRequest.java:42-58` |
| 6.29 | `parseCacheHeaders` is used and `Request.shouldCache()` is left at its `true` default, so API responses — including login and household payloads — are written to Volley's **unencrypted** disk cache. | `GsonWebRequest.java:113`, `MultipartWebRequest.java:135` |
| 6.30 | `getSimpleGson(prettify, replace)` caches the first instance, so a later `prettify = true` is silently ignored. | `Utils/.../StaticUtils.java:102-110` |
| 6.31 | Volley queues are created in three places (`StaticUtils` static, `SyncScheduler.onCreate:52`, `LoginActivity.init:69`) and **none is ever stopped**. Each queue starts one cache thread plus four network dispatchers. `SyncScheduler` creates a fresh queue per JobService instantiation. | as listed |
| 6.32 | Empty Volley error listeners swallow network failures silently. | `SyncScheduler.java:276-278, 309-311` |
| 6.33 | `ZipDownloadManager` closes its cursor only inside the `moveToFirst()` branch, so an empty query leaks the cursor **and neither callback fires** — the caller waits forever. An early `return` for a non-matching download id leaves the receiver registered indefinitely, holding its `Context`. | `TDS/.../util/ZipDownloadManager.java:44-74` |
| 6.34 | `SyncService.onDestroy` neither cancels the `postDelayed` message loop nor nulls `instance`, so the loop keeps firing against a destroyed Service and `isRunning()` returns `true` forever. The loop itself runs on the **main thread** and performs database reads. | `TDS/.../services/SyncService.java:82-91, 195-199` |
| 6.35 | `LocationUtils.isPointInPolygon(GeoPoint, KmlDocument)` casts every `KmlFeature` to `KmlPlacemark` unchecked → `ClassCastException` on any KML containing folders, which real block-boundary KML routinely does. `geometry.mCoordinates` can also be null → NPE. Points exactly on a boundary are undefined under ray casting, so a household on a block edge can be judged outside it. | `GeoMap/.../LocationUtils.java:51-67` |
| 6.36 | `FusedLocationHelper` is 100% commented out — a dead file. (The commented code also had an inverted permission check: it requested updates only when permission was **not** granted.) `CustomMapUtils.setMapOfflineSourceTest` is likewise dead but compiled. | `Utils/.../location/FusedLocationHelper.java`, `CustomMapUtils.java:100-169` |
| 6.37 | `AnnexDao.getAnnexCount(String)` uses a `:identifier` named placeholder where the rest of the codebase uses `?`. Android binds positionally so it happens to work, but it relies on behaviour the surrounding code does not assume. | `FormBuilder/.../database/dao/AnnexDao.java:51` |
| 6.38 | `PermissionRequestHandler.askPermission()` returns early only when the permission is granted **and** `shouldShowRequestPermissionRationale` is false, so it can show a "Permission Required" dialog for an already-granted permission. `requestSpecialPermissions` iterates a `HashMap`, giving non-deterministic prompt order, and pops only one handler per resume. `FileManager.requestAllPermissions` launches the Settings screen on top of the live runtime-permission dialog, and `requestRequiredPermissions` re-prompts forever on API 30+ because it checks `hasAllPermissions` (which includes `MANAGE_EXTERNAL_STORAGE`) before requesting the runtime subset. | `Utils/.../CustomActivity.java:379-404, 749-758`, `FileManager.java:110-128` |
| 6.39 | `AnnotationProcessor.process()` only prints `Diagnostic.Kind.NOTE` — it is a stub. It also does not override `getSupportedSourceVersion()`, so javac warns about RELEASE_6. `ClassSchema.declaredFields` is a `List<String>`, discarding the type and order information that `FieldSchema` exists to carry; `FieldSchema` and `SchemaRegistry` are unreferenced. | `DatabaseSchemaGenerator/.../AnnotationProcessor.java`, `Database/.../pojos/*` |
| 6.40 | `Database` declares `api project(':DatabaseSchemaGenerator')`, putting the processor and `auto-service` on the consuming app's compile and runtime classpath. It should be `compileOnly` for the annotations plus `annotationProcessor` for the processor. | `Database/build.gradle:29` |
| 6.41 | `SqlGenerator` ships a **Microsoft SQL Server DDL generator inside the APK** — dead weight in the app and a disclosure of the server schema, including trigger bodies, to anyone who unpacks it (trivial given §5.5). It belongs in a desktop/CI tool. | `Database/.../SqlGenerator.java` |
| 6.42 | `pk.gov.pbs.utils.Application` shadows `android.app.Application`, forcing fully-qualified names at every use site. | `Utils/.../Application.java:4` |
| 6.43 | `SGExpenditureKBI4x`/`8x` use `Resources.getIdentifier()` resource reflection in five places — **[verified]** lint `DiscouragedApi`. It defeats resource shrinking and breaks under minification. | `FormBuilder/.../inputs/grouped/checked/subgroups/*` |
| 6.44 | Validator error statements are hardcoded English with a `//Todo` for localisation, in an app whose own `LabelProvider` defines an Urdu locale. Enumerators see English validation errors. | `FormBuilder/.../validator/Validator.java:67-68` |
| 6.45 | The example app sets `android:allowBackup="true"` with no `dataExtractionRules` exclusions, so the survey database and the plaintext login payload can be extracted via `adb backup` or cloud backup. The framework provides no guidance to the contrary. | `app/src/main/AndroidManifest.xml:7` |
| 6.46 | `LoginActivity` does not set `FLAG_SECURE`, so the credential screen can be screenshotted or screen-recorded. The password field is correctly `textPassword`. | `TDS/.../activities/LoginActivity.java` |
| 6.47 | 18 `[Overdraw]`, 10 `[UseCompoundDrawables]`, 7 `[ScrollViewSize]`, 6 `[SpUsage]` (text sizes in `dp`), 5 `[NestedWeights]`, 4 `[HardcodedText]`, 4 `[Autofill]`, 3 `[IconLocation]`, 2 `[ContentDescription]`, 1 `[CustomSplashScreen]`, 1 `[RtlEnabled]` — layout and accessibility hygiene. `[SpUsage]` is worth fixing: `dp` text ignores the user's font-size setting, which matters for all-day tablet use. | mostly `TDS/res/layout/*` |

---

## 7. Architecture assessment

### 7.1 What the framework gets right

These are genuine strengths, not consolation prizes.

**The module decomposition is correct.** Six modules with a clean dependency direction — `Utils` → `Database`/`GeoMap` → `FormBuilder` → `TDS` → app — with no cycles. `TDS` re-exporting its dependencies via `api` so the app only declares `implementation project(':TDS')` is exactly right: one dependency for the app author, full type visibility, and the framework retains the freedom to reorganise internals.

**The section abstraction is the right decomposition of the problem.** `ActivitySection` → `ActivitySectionHousehold` / `ActivitySectionMember` / `ActivitySectionMemberIterative` / `ActivitySectionHouseholdIterative` captures the four shapes a survey section can actually take. A new app author picks a base class and the iteration, roster and member-spinner machinery comes for free. `ActivitySectionHouseholdIterative` being 11 lines is the proof that the hierarchy is factored correctly.

**Separating the question map from the section activity is the framework's best decision.** `QuestionnaireMap` owns question construction, validation, skip patterns and jumps; `ActivitySection` owns lifecycle and views; `ViewModelSection` owns data access. This means a survey author writes *survey logic* in one file and never touches Android lifecycle code. For the actual users of this framework — statisticians and survey programmers, not Android engineers — that is the difference between a usable tool and an unusable one.

**`FormContext` as an explicit identifier-tuple is a strong idea.** Rather than threading household/member/iteration ids through every signature, the framework has one object carrying the coordinates of "where am I in this survey", with `@PrimaryIdentifier`…`@QuaternaryIdentifier` annotations letting each model declare which coordinates apply to it. `FormContextUtil.generatePredicateAndArgs` then derives the query from the model plus the context automatically. The bugs in §4.18 are in the *implementation* of this idea; the idea itself is the right one, and it eliminates an enormous class of "wrote the answer against the wrong member" bugs.

**Version-suffixed database filenames.** `<user>_v<version>.db` (§3.12) is a pragmatic defence against the destructive `onUpgrade` — a new schema simply cannot corrupt an old database. It needs the migration half finished, but the instinct was sound.

**Per-operator database files.** Scoping the database to the logged-in operator gives natural data separation on a shared tablet.

**The validator design is extensible in the right way.** `IValidator`/`Validator` with `predicate()`, `getErrorStatement()` and `getRuleStatement()` as the three things a rule must provide, plus a `Jump` return from `validate()` that unifies validation and skip logic — that is an elegant model. `getRuleStatement()` in particular is thoughtful: it lets the UI *explain* the rule, not just report a failure. The package is pure logic with no Android dependencies, so it is also the most testable code in the framework.

**The input hierarchy is coherent.** `Askable` → `SingularInput`/`GroupInput`, with a parallel `AskableAdapter` → `SingularInputAdapter`/`GroupInputAdapter` view-binding hierarchy, is a clean separation of "what is being asked" from "how it is rendered". The breadth of `inputs/grouped/*` (grids, KBI/SPI/CBI combinations, expenditure subgroups) reflects real survey-instrument requirements rather than speculative generality.

**The `DatabaseSchemaGenerator` plan is the right call.** Replacing runtime reflection with a build-time-generated JSON schema addresses the deepest problem in the `Database` module — and it simultaneously fixes §6.18 (field order), most of §5.5 (obfuscation safety), and a large part of the reflective performance cost. See §7.2.

**Model-driven schema generation for both device and server.** Having one model class produce both the SQLite table and the MS SQL Server DDL is the right ambition — a single source of truth for the schema. The divergence bug (§6.20) is worth fixing precisely *because* the goal is correct.

**Explicit `tsCreated`/`tsUpdated` handling.** `FormRepository.replace()` stamping `tsUpdated` on anything implementing `Table` is good discipline for a system that has to reconcile device and server state.

### 7.2 The central architectural problem: reflection as the ORM's contract

`Database` derives table names from `Class.getSimpleName()` and column names from `Field.getName()`, and it reads and writes via `Field.get`/`Field.set`. Six consequences follow, and every one of them appears in this audit:

1. **Obfuscation-hostile.** R8 renames the identifiers the schema is built from, so enabling minification destroys the database. With no keep rules in `Database` (§5.5), this is a live landmine.
2. **Column order is undefined.** `getAllFields` builds a `HashMap` (§6.18). Declaration order — which the server-side DDL and any positional access depend on — is not preserved.
3. **No compile-time validation.** An unsupported field type is discovered at first run, not at build time. `extractObjectFromCursor` silently skips types it does not recognise, leaving the field at its default (§3.6's sibling problem).
4. **Two sources of truth that disagree.** `getAllFields` (declared fields, including private) versus `model.getFields()` (public only) yield different column sets, so a private `@PrimaryKey` becomes a column that is not recognised as a key (§6.18).
5. **Runtime cost.** `FormContextUtil` performs four full-hierarchy reflective scans per predicate, each allocating a `HashMap` and a `Field[]`, with no caching. On a roster of 20 members with hundreds of questions this is thousands of redundant scans and a great deal of garbage.
6. **`setAccessible(true)` is called inside every field loop** (`getContentValuesFromModel`, `getChangedValues`) rather than once at schema-build time.

**The `DatabaseSchemaGenerator` plan is the right fix.** Concretely, I would suggest the generated artefact carry more than field names:

```json
{
  "version": 12,
  "classes": {
    "pk.gov.pbs.tds_example.models.Roster": {
      "table": "Roster",
      "tableVersion": 3,
      "primaryKey": ["aid"],
      "uniqueIndices": { "default": ["pcode", "hhno", "sno"] },
      "fields": [
        { "name": "aid",   "order": 0, "javaType": "java.lang.Long",   "sqlite": "INTEGER", "server": "[BIGINT]",       "primaryKey": true, "autogenerate": true },
        { "name": "pcode", "order": 1, "javaType": "java.lang.String", "sqlite": "TEXT",    "server": "[VARCHAR](32)",   "notNull": true },
        { "name": "isHead","order": 2, "javaType": "java.lang.Boolean","sqlite": "INTEGER", "server": "[BIT]" }
      ]
    }
  }
}
```

Recommendations for that work:

- **Emit `order` explicitly** and have the runtime sort by it. This is the whole point of the exercise — do not rely on any map's iteration order at either end.
- **Carry both the SQLite type and the server type** in the generated file, from one annotation-processing pass, so device and server schemas cannot drift (§6.20). Generate the T-SQL DDL as a build artefact in `build/generated/` and delete `SqlGenerator` from the shipped library (§6.41).
- **Fail the build, not the app.** The processor should reject unsupported field types, a model with no primary key, a `@Unique` on a private field, and duplicate identifier annotations — with `Diagnostic.Kind.ERROR`. Every failure moved from runtime to compile time is a field crash that never happens.
- **Generate accessors, not reflection.** If the processor emits a small `RosterBinder implements ModelBinder<Roster>` with plain `bind(ContentValues, Roster)` and `read(Cursor)` methods, you eliminate reflection from the hot path entirely — which removes consequences 1, 3, 5 and 6 above, makes R8 safe without keep rules, and is measurably faster. This is how Room works, and it is worth the extra generator effort.
- **Make the schema version monotonic and explicit**, not a sum of table versions (§3.12, §4.1).
- **Keep reflection as a debug-only fallback** behind `BuildConfig.DEBUG` so a missing generated schema fails loudly in release rather than silently degrading.
- Switch the annotations to `RetentionPolicy.CLASS` once nothing reads them at runtime, and make the dependency `compileOnly` + `annotationProcessor` (§6.40).

### 7.3 Other architectural concerns

**Everything is a `String` (`ValueStore`).** Storing every answer as a formatted string is the root of §3.8 (locale corruption), §3.9 (mutable shared constants), §6.25 (no `equals`/`hashCode`), §6.26 (lossy coercion) and the boolean inconsistency in §3.7. A survey answer is a small closed set of shapes — integer, decimal, text, date, coded option, multi-select — and modelling it as a sealed hierarchy or a tagged union would make most of those bugs unrepresentable. If a full change is too invasive, the minimum viable improvement is: immutable, `Locale.ROOT` serialisation, a declared type tag, and real `equals`/`hashCode`.

**`DEBUG_MODE` as a single global boolean.** One constant currently controls authentication, backup integrity, logging, error handling, sync cadence and UI disclosure (§2.1). These are independent concerns with different appropriate defaults. Replace it with `BuildConfig.DEBUG` for build-type behaviour plus a small explicit configuration object for the rest, and make every security-relevant flag fail closed.

**Static mutable state is pervasive.** 23 static non-final fields in the framework, including a `Service` (`SyncService.instance`, `LocationService.instance`), a `Dialog` (§5.9), navigation flags (§5.10), the session (`sLoginPayload`), the database handle (`FormRepository.mFormDatabase`), and a retry counter shared across activities (`CustomActivity.mLocationAttachAttempts`). Each is a cross-request state-bleed or leak. Because the framework is the *substrate* for many survey apps, state that outlives the object it describes is a recurring defect generator rather than a one-off bug.

**`ExceptionReporter.handle()` as the universal error strategy.** Roughly a hundred `catch` blocks delegate to one static method with no notion of severity, recoverability or context. A framework needs at least three distinct behaviours — recoverable-and-logged, user-visible-and-recoverable, and fatal — and callers need to choose. The current single entry point is what makes §2.2's inversion so damaging.

**No test coverage.** The three test files (`ExampleUnitTest`, `ExampleInstrumentedTest` ×2) are IDE templates. For ~49,000 lines carrying a national survey, that is the single largest risk multiplier in this report: every finding above could have been caught by a test, and nothing prevents any of them from returning. The validators, `ValueStore`, `FormContextUtil` and the `Database` type mapping are all pure logic with no Android dependencies — they can be unit tested today with no infrastructure work.

**Database work is synchronous in disguise.** §5.24. Pick one concurrency model and make the API honest about it.

**Error handling in the sync pipeline.** §4.4 plus §6.32 plus §4.15 mean a sync failure produces no retry, no user-visible signal, and a log line in world-readable storage. For a system whose entire purpose is getting data from tablets to a server, sync needs to be the most observable and most reliable subsystem, not the least.

---

## 8. Recommended order of work

**Phase 0 — do these first; they are small and they unblock everything else**

1. `DEBUG_MODE = BuildConfig.DEBUG` (§2.1) — closes §3.1, §3.2, §3.3, §4.12, and half of §4.9 and §5.14 in one line.
2. Fix `ExceptionReporter` so it logs and returns (§2.2).
3. Delegate to the previous handler in `ActivitySection` and remove `System.exit(0)` (§2.3).
4. Add the missing `break` statements in `extractFieldFromCursor` (§3.6).
5. Fix the `WHERE null` predicate guard (§3.4) — silent backup loss.
6. Add the canonical-path check in `decompress` (§3.5).
7. `Locale.ROOT` in `ValueStore` (§3.8).
8. `return new OptionalValidator(construct(subVal[1]))` (§3.11).

Each is a few lines. Together they remove all twelve S1 findings except §3.7, §3.9 and §3.12.

**Phase 1 — stop the crashes and the data leaks**

9. `foregroundServiceType` (§4.2) and `ContextCompat.registerReceiver` (§4.3) — the app currently crashes on Android 14+ tablets.
10. `exported="false"` on the sync service and receiver; validate the `hh_identity` payload (§4.5).
11. `setPackage(getPackageName())` on every internal broadcast (§4.6).
12. Call `jobFinished()`, or migrate to `WorkManager` (§4.4).
13. Boolean and BLOB write path, plus a migration for existing `'true'`/`'false'` rows (§3.7).
14. `EncryptedSharedPreferences` for the login payload; clear the static session on logout (§4.16, §4.17).
15. Move all diagnostic logging to app-private storage and remove the response-body logging (§4.15, §4.9).
16. Make `ValueStore` immutable (§3.9).
17. Fix the `unbindLocationService` gate (§5.8) and the static `DatePickerDialog` (§5.9) — the two clearest leaks.
18. UTF-8 multipart encoding (§4.10).

**Phase 2 — structural**

19. Write tests for `validator/*`, `ValueStore`, `FormContextUtil` and the `Database` type mapping. Do this **before** Phase 3 so the refactor has a safety net.
20. Finish `DatabaseSchemaGenerator` per §7.2, including generated binders.
21. Real database migrations plus recovery of orphaned `*_v*.db` files (§3.12, §4.1).
22. Evaluate the conjuncts in `Validator` (§3.10) — and expect it to surface previously-hidden data-quality problems in existing datasets, which is the point.
23. Pick one concurrency model and remove `getFutureValue` (§5.24).
24. Strip `Utils` back to the permissions it genuinely needs; eliminate `MANAGE_EXTERNAL_STORAGE` (§5.6).
25. Streaming sync and backup (§5.26, §4.11).

**Phase 3 — hardening and modernisation**

26. Write the keep rules, then enable R8 and `shrinkResources`; add a signing config (§5.5).
27. Certificate pinning and a `network_security_config.xml` (§5.1).
28. Rotate `INTEGRITY_CHECK_KEY` (Mapbox: removed 2026-12-15, §5.4); move integrity checking server-side (§5.2, §5.4).
29. Align `minSdk`/`targetSdk`/`compileSdk`/Java level across modules; replace `lifecycle-extensions`; update AppCompat (§6.10, §6.11).
30. Pin JitPack dependencies to commit SHAs and add dependency verification (§6.12).
31. `allowBackup="false"` plus `dataExtractionRules`; `FLAG_SECURE` on the login screen (§6.45, §6.46).
32. Replace `AsyncTask`; address the deprecation list (§6.1-6.9).
33. Add CI: `assembleRelease`, `lint` with `abortOnError` for the checks you have fixed, unit tests, and a secret scanner.

---

## 9. Coverage record

| Module | Files | Lines | Depth |
|---|---:|---:|---|
| `Database` | 15 | 2,260 | Every class read in full |
| `DatabaseSchemaGenerator` | 12 | 174 | Every class read in full |
| `Utils` | 21 | 4,453 | Every class read in full |
| `GeoMap` | 8 | 1,370 | `LocationUtils` read in full; `CustomMapUtils`, the views and `SampleGeoMapActivity` read in the areas governing lifecycle, tile sources and receivers |
| `FormBuilder` | 176 | 24,718 | `core/*` (`ActivitySection`, `ViewModelSection`, `QuestionnaireMap`, `Question`, `QuestionnaireManager`), `utils/*` (`ValueStore`, `FormContextUtil`), `validator/*`, `database/*` read closely; `inputs/*` (≈60 classes) and `models/*` swept for the defect classes found in the core |
| `TDS` | 67 | 15,860 | `CustomApplicationBase`, `Constants`, `LoginActivity`, `services/*`, `util/ZipDownloadManager`, `database/FormRepository`, manifest read in full; the remaining activities and fragments swept, with lint results covering all of them |

**Classes with no findings** (clean on review): `IDatabaseWrite`, `IOnSuccess`, `UXEvent`, `ILocationChangeCallback`, `LazyGetter`, `IOnAnswerHandler`, `IOnAskableAnswer`, `IErrorStatementProvider`, `QuestionActor`, `QuestionButtonGroup`, `ThemedCustomActivity`, `InertPolygon`, `Range`, `Operation`, `TriggerType`, and the annotation declarations in `DatabaseSchemaGenerator/annotations/*` (aside from the retention note in §7.2).

**Not covered:** XML layouts and resources beyond what lint reported; the `:app` demo module (out of scope by agreement); the server-side API; and the `module/*/build/` generated sources.

---

*Findings marked **[verified]** are backed by a build or lint run reproducible with the commands in §1. Line numbers refer to the working tree at `c841bbc`, including the uncommitted `module/main` submodule pointer and the modified `MemberGadgets.java`.*

---

## 10. Findings from the Drug Use Survey test campaign (2026-11-13)

Found while building and testing the Drug Use Survey app on the emulator; details and test
steps in `drug-use-survey/docs/TEST_REPORT.md`. None is fixed unless stated.

| # | Severity | Finding | Where |
|---|---|---|---|
| 10.1 | S1 | **Fixed (TDS 8a8485b, 2026-12-01; checked on the T80 2026-12-15).** `SectionFragment.onStop` stores the confirmed answers (`saveOpenEntryInBackground`); first save inserts, later saves update the same row; skipped while an earlier question is unlocked. Was: **An open entry is not saved when the app goes to the background.** A section entry is stored only when the enumerator leaves it (next section, other member, Exit) or on a crash. If Android kills the app in the background, or it is force-stopped, the answers since the last save are lost (reproduced: two answers of Section 12). Fix: best-effort save in `onStop`, like `saveOpenEntryBeforeCrash`. | `SectionFragment` |
| 10.2 | S2 | **Fixed (2026-12-15; checked on the T80):** `BlockBoundary` added to `MetaManifestBase.FRAMEWORK_MODELS`, so every app gets its table (database upgrade adds it). Was: **"Start Listing" crashes.** `ListingActivity.setupBlockBoundary` queries the table `BlockBoundary`, which is never created (`BlockBoundary` is a pojo, not a registered model). Found by a random-input run; reproduced by one tap on the main menu, in the training build. | `ListingActivity` |
| 10.3 | S2 | **By design (user, 2026-12-15; DECISIONS.md):** enumerators work section by section and choose the member in the spinner. Was: **"Go to next section" does not keep the member.** `navigateToSection` sets the first member of the list, and the next section then opens the first member without a completed entry. In a member-by-member interview the answers can go to the wrong member; the member's name is hidden once the form scrolls. | `SectionFragment.navigateToSection`, `MemberSectionFragment.determineCourseOfAction` |
| 10.4 | S3 | **Fixed (2026-12-15; checked on the T80):** the section tab bar and the questions' reset / lock buttons take no key focus; Enter reaches a question's next button, which on a locked question scrolls to the next unlocked question and flashes it (user, 2026-12-15). Was: **The Enter key can open another section.** When no input has focus (for example after a validation message), Enter lands on a section tab and selects it; the current entry is saved and another section opens. | section tabs (`activity_section_fragments.xml`) |
| 10.5 | S3 | **Fixed (2026-12-15):** a sub-input without answers leaves its slots empty (test `GroupInputCheckedTest`). Was: `GroupInputChecked.getAnswers()` throws a `NullPointerException` when a sub-input that was never shown returns no answers; `GroupInputRadioChecked` has the null check. A custom validator that reads a grid crashes the app. | `GroupInputChecked.getAnswers` |
| 10.6 | S3 | **Fixed (2026-12-15):** `MemberFilter` keeps active members only, before the app's criteria (test `MemberFilterTest`). Was: `MemberSectionFragment.filterHouseholdMembers()` keeps deleted members (the roster's version skips them), so a deleted member can be "the next member". | `MemberSectionFragment` |
| 10.7 | S3 | A changed answer does not re-check later questions; only a critical question removes the answers of questions that are then skipped (see DECISIONS 2026-11-12). | `QuestionnaireAdapter`, `NavigationToolkit` |
| 10.8 | S4 | The "specify" dialog accepts any characters, also only spaces (4-255 characters), and an app cannot add a validator to it. | `SpecifiableSelectable` |
| 10.9 | S4 | `ViewModelSection.getSectionEntriesFor(model, formContext)` filters by the current member although its Javadoc says household; a `MemberModel` cannot be created in a unit test (its constructor reads the login from the application); `fillModel` only logs a failed export of a group input. | `ViewModelSection`, `MemberModel`, `QuestionnaireManager` |

## 11. Findings from the "Inputs" test section (2026-12-01)

Found while building the section "Inputs" of the demo app (`tds-dev-app/app`, package
`pk.gov.pbs.tds_dev.inputs`): one question for every input of FormBuilder's `inputs` package,
answered on the emulator (training debug build) and the stored row read with `sqlite3`.
11.1-11.5 blocked the section and are **fixed in the working copy of FormBuilder, not committed**
(checked on the emulator; no unit test, FormBuilder has no Robolectric yet). The others are open.

| # | Severity | Finding | Where |
|---|---|---|---|
| 11.1 | S1 | **Fixed (FormBuilder 63ae140, 2026-12-01).** `HouseholdMembersSpinnerInput` crashed the app as soon as it was shown: the first item ("Household Members", no member) sets a null answer and `syncViewAndData()` calls `getAnswer().toInt()`. Every use of the input crashed. Fix: return when there is no answer. | `HouseholdMembersSpinnerInput.syncViewAndData` |
| 11.2 | S1 | **Fixed (FormBuilder 63ae140, 2026-12-01).** A group question with a `GroupInputSPI` / `GroupInputSPI3x` whose options come from the labels hung the app (ANR, killed): `SpinnerInput.getOptions()` stops at a null label, but `LabelProvider.getLabel()` never returns null in debug builds ("Label not found for index: ...") — an endless loop. Release builds return null, so the hang is debug-only. Fix: ask `hasLabel()`. See 11.12. | `SpinnerInput.getOptions` |
| 11.3 | S1 | **Fixed (FormBuilder 63ae140, 2026-12-01).** `GroupInputGridButton` threw `RuntimeException("Illegal method call")` from `importAnswer`, `exportAnswer` and `syncViewAndData`. `importAnswer` runs for every question when a section is opened with a stored entry, so the section could not be opened again (debug builds rethrow). Fix: the three methods do nothing (buttons hold no answer). | `GroupInputGridButton` |
| 11.4 | S1 | **Fixed (FormBuilder 63ae140, 2026-12-01).** Validating an unanswered rating question crashed (`vsArr[0]` on a null row: `RatingBarAdapter.getAnswers()` leaves rows null). It happened on resume (every entry with the rating unanswered) and on "next". Fix: `SingularInputAdapter.performValidationCheck` treats a null row as an empty answer. | `SingularInputAdapter.performValidationCheck` |
| 11.5 | S1 | **Fixed (FormBuilder 63ae140, 2026-12-01).** `GroupInputChecked.hideUnanswered()` / `showAll()` crashed (`cbi` null) when the question was locked before its view was bound (pressing "next" right after a rating question auto-advanced). Fix: without a view the stored answer decides (`isComplete()`). | `GroupInputChecked` |
| 11.6 | S1 | **Fixed (2026-12-15; checked on the T80):** every confirmed answer is stored (`onAnswerConfirmed` → `AnswerSaveScheduler`); the crash save stores confirmed answers only (DECISIONS 2026-12-15). Was: **Crash save is not reliable.** After the first crash the open entry was stored (S1-S4); after the later crash and the ANR nothing more was stored, so all answers since then were lost (three times). Together with 10.1: an entry should be saved after each answer. | `CrashHandler`, `SectionFragment` |
| 11.7 | S2 | **Fixed (2026-12-15; checked on the T80):** `makeACKBI` loads the text and the id (`storedAckbiAnswers`); before, the input refused the text alone, so nothing was shown and the resume stopped there. Was: **A finished entry with a singular `AutoCompleteKeyboardInput` cannot be resumed past it.** `makeACKBI` restores only the text, but the input counts as answered only with the text and the id (`__<index>`), so a closed entry reopens at that question and asks it again. (The group version `giACKBI`, used by the Drug Use Survey, is not affected.) | `QuestionnaireMap.makeACKBI`, `AutoCompleteKeyboardInput.hasAnswer` |
| 11.8 | S2 | **Fixed (2026-12-16, task 001; T80):** the validator reaches all four fields and they are laid out; stores `a1`, `a2`, `b1`, `b2`. Was: **`GroupInputDoubleDualKBI` cannot be used.** Its four keyboard inputs are created without the validator, so a required question passes empty; the question is passed automatically and shown with no inputs; nothing is stored. | `GroupInputDoubleDualKBI` |
| 11.9 | S2 | **A required spinner accepts "Select Appropriate Option".** The placeholder is position 0 and is stored as answer 0; `RequiredValidator` passes. Seen with `GroupInputSPI`. | `SpinnerInput`, `RequiredValidator` |
| 11.10 | S2 | **`SGExpenditureKBI4x` reverses typed digits**: after each character the cursor goes back to the start ("10" is stored as 01, "500" as 005). | `SGExpenditureKBI4x` text watcher |
| 11.11 | S2 | **`GroupInputChecked` with a code label (`<index>_tv`) stores none of its sub-inputs**: `exportAnswer` exports either the extras or the sub-inputs, never both. All `prepareGI_CheckedExpenditure...` helpers pass the extras. Not reproduced on the emulator (the section has no `_tv` label); read from the code. | `GroupInputChecked.exportAnswer` |
| 11.12 | S2 | **Debug and release builds behave differently for missing labels**: `getLabel()` returns a "Label not found" text in debug builds and null in release builds. Code that checks `label != null` (spinners, `DateInput`, `GroupInputKBI2x/3x`) works differently in the two builds (11.2 hung only in debug). | `LabelProvider.output` |
| 11.13 | S3 | `GroupInputCheckedKBI_SPI` stores the spinner position from 0 (Goats, the second option, is stored as 1) while `SpinnerInput` stores codes from 1; the builder never passes extras, so `exportAnswer` always throws at `getExtra(0)` (swallowed by `fillModel` after a, b, c are set); unanswered, `mAnswers[0].toInt()` is a null pointer. Options come only from a Java list ("No Option Provided" otherwise), not from labels. | `GroupInputCheckedKBI_SPI` |
| 11.14 | S3 | `GroupInputGridData` shows its labels but not the values of its data inputs, and stores nothing. | `GroupInputGridData` |
| 11.15 | S3 | **Fixed (2026-12-16, task 001):** only buttons with a label are shown. Was: `GroupInputButtonedKBI` always shows three buttons; without `_btn_2` / `_btn_3` labels they read "Label not found ..." (debug) or are empty (release). | `GroupInputButtonedKBI.inflate` |
| 11.16 | S3 | Hints are read with the wrong method: `AnnexInput` checks `hasHint(<index>_kbi_1)` but calls `getLabel(...)`; `GroupInputAnnex` checks `hasHint(<index>_kbi)` but calls `getHint(<index>)`. Both show "Label not found ...". `GroupInputAnnex` also has the hard-coded hint "Enter annex code". | `AnnexInput`, `GroupInputAnnex` |
| 11.17 | S3 | The "specify" dialog refused a text given before ("Canal": Proceed did nothing, no message; "River" worked; cause not found). It also refuses texts under 4 characters ("Car", "Ox") with hard-coded English messages, and Cancel stores a default text. `GroupInputRBI.IGNORE_CLEAR_CHECK_ALL` is static mutable state. | `SpecifiableSelectable` |
| 11.18 | S3 | A group or button question that collects no answer is emptied when locked (`hideUnanswered` hides the buttons of `GroupInputGridButton`). | `GroupInputGridButton`, `Askable.hideUnanswered` |
| 11.19 | S4 | Survey-specific code inside the framework: HBS headings in `SGExpenditureKBI4x` ("Paid and Consumed (Report value in Whole rupees)"), the "Purchase Point" options of `prepareGI_Checked...WithPP`, the "temporary fix due duplication in HBS brands list" in `SpinnerInput.syncViewAndData` (changes an answer with `%`), the "Select Appropriate Option" text. | FormBuilder |
| 11.20 | S4 | Label conventions differ by input: radio and spinner options `<index>_<code>`, check boxes `<index><code>`; `SGExpenditureKBI4x` uses `_a.._d` for titles and `_1.._4` for hints, `SGExpenditureKBI8x` `_1.._8` for titles and `_b.._d` for headings. An unchecked check box is stored as NULL (`GroupInputCBI`) but an unchecked `GroupInputChecked` as 2. A label ending in "(specify)" gets "(Specify)" appended. | FormBuilder inputs |
| 11.21 | S4 | No fluent builder for `GroupInputSPI`, `GroupInputSPI3x`, `GroupInputDualKBI`, `GroupInputDoubleDualKBI`, the grids `GridData` / `GridButton`, `GroupInputSection`, rating questions and button questions; `prepareGI_KBI2x(index, type)` is ambiguous. | `QuestionnaireBuilder` |
| 11.22 | S2 | ~~**The login screen ships a password.**~~ **Fixed 2026-12-16:** the preset text is removed from the password field; `LoginLayoutTest` fails if the username or password field gets a preset text again. The password stays in the git history of the public repository: change it on the server if it is a real account. | TDS `activity_login.xml` |
| 11.23 | S4 | `QuestionnaireMap(startFrom)` is ignored when an entry is resumed: `getResumedQuestions()` starts at question 0, so a map that starts later resumes at its first (unasked) question. | `QuestionnaireMap.getResumedQuestions` |
| 11.24 | S2 | **A question with only a `GroupInputGridData` blocks the form.** Its "next" does nothing (no message); only the lock button moves on. A completed entry is resumed at that question instead of at "Section completed", because the resume treats a question that collects nothing as unanswered (seen on the T80, demo G23, 2026-12-16). Fix: treat questions without answers (GridData, GridButton, button groups) as inert in `ResumeRule` and let "next" pass them. | `GroupInputGridData`, `ResumeRule`, `NavigationToolkit` |
| 11.25 | S3 | Singular `DateInput` (demo S8): the digits typed into day / month / year were not kept; the question was confirmed with 24/12/2026 (apparently the date picker's default), a future date of birth accepted by `required`. The group version (`GroupInputDate`, G6) keeps typed digits. Cause not found yet. | `DateInput` |
| 11.26 | S3 | `GroupInputDualKBI` creates its two keyboard inputs without the validator (only `hasAnswer()` checks that both are filled), so rules such as `natural:0:20` are not applied to its fields (noticed by the worker in task 001). When fixing it, also give the fields the stored values in `importAnswer` (see 11.27), otherwise resume breaks. | `GroupInputDualKBI` |
| 11.27 | S2 | ~~A resumed `GroupInputDoubleDualKBI` came back empty.~~ **Fixed 2026-12-16:** `importAnswer` filled only `mAnswers`, not the four keyboard inputs that are shown and validated, so a stored G13 was asked again ("Unable to Proceed: Sub-Question 1") and resume stopped there; the empty fields then replaced the stored values (1,2,3,4 → NULL on the T80). Now `importAnswer` uses `setAnswer(i, …)` and returns false when nothing is stored; test `GroupInputDoubleDualKBITest`. | `GroupInputDoubleDualKBI` |
| 11.28 | S4 | `FormContext` grows without limit: `UtilsDao.setFormContext` calls `replaceOrThrow` with an empty `aid`, so every section, member or iteration change inserts a new row (40 rows in one T80 session of 13 sections, many identical); readers only use the newest row of a household (`ORDER BY aid DESC LIMIT 1`). Options: update the household's latest row instead of inserting, or keep the log and prune old rows per household. | `UtilsDao.setFormContext`, `SectionFragment.persistFormContextOrWarn` |
| 11.29 | S2 | **Deferred 2026-12-16 (user): temporary, the code is removed in a future build.** **The server address can be changed with a fixed code.** Main menu → settings accepts a new Web API host when the code is `2247` (in the public source), the first 4 characters of MD5(host + `INTEGRITY_CHECK_KEY`) (also computable from the source), or empty in debug builds. Anyone holding a device can send its uploads to their own server; the address is forced to `http://` (cleartext). | `MainMenuActivity` (IP switch) |
| 11.30 | S4 | ~~An empty password shows "Please enter password" on the username field.~~ **Fixed 2026-12-16:** shown on the password field; the check is `LoginActivity.firstInvalidField`, test `LoginActivityValidationTest`. | `LoginActivity:141` |
