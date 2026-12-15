# CLAUDE.md — TDS (tds-dev-app)

Read this first in every TDS session, then `docs/MASTER_CONTEXT.md` (index; open only the topics the task needs),
`docs/ROADMAP.md` and `docs/CODING_STYLE.md` (mandatory style guide for all code you write or edit). Backlog of known
defects: `docs/FRAMEWORK_AUDIT.md`. Workspace map (other projects, shared domain knowledge): `../WORKSPACE.md`.

## What this is
TDS is a Java Android framework (by PBS) for building survey/census data-collection apps. The target app: forms are
created on the ERP portal, delivered as JSON, rendered on device with validation rules, and auto-synced.

## Layout
```
tds-dev-app/            ← Gradle root (git) — this project
├── CLAUDE.md, AGENTS.md
├── docs/               ← MASTER_CONTEXT.md + topics/, ROADMAP.md, CODING_STYLE.md, DECISIONS.md, FRAMEWORK_AUDIT.md, guides
├── scripts/            ← check_context.py (checks the knowledge index)
├── app/                ← dev/sample app (pk.gov.pbs.tds_dev)
└── modules/            ← each is a separate git submodule (public GitHub, PakistanBureauOfStatistics/TDS-*)
    ├── utils/Utils/                          :Utils                    pk.gov.pbs.utils
    ├── schema/DatabaseSchemaGenerator/       :DatabaseSchemaGenerator  (pure Java, annotations)
    ├── database/Database/                    :Database                 pk.gov.pbs.database
    ├── formBuilder/FormBuilder/              :FormBuilder              pk.gov.pbs.formbuilder
    ├── geoMap/GeoMap/                        :GeoMap                   pk.gov.pbs.geomap (osmdroid wrapper)
    └── main/TDS/                             :TDS                      pk.gov.pbs.tds (main module, app UI)
```
Related projects (read for reference; never edit them because of TDS): `../drug-use-survey` (DUS app built on these
modules), `../ProjectBR` (Kotlin rewrite of TDS), `../ProjectBR-DUS`. Shared helper scripts: `../tools`.

Dependency direction (bottom → top): Utils → DatabaseSchemaGenerator → Database → FormBuilder / GeoMap → TDS → app.
A lower module must never depend on a higher one.

## Modules
- **TDS** — main module; uses and re-exposes the others; app UI (login, main menu, start survey, listing, …).
- **FormBuilder** — abstract base classes for form components: section activities, inputs, validators, UI components.
- **Database** — minimal ORM building tables from model classes (currently reflection-based).
- **DatabaseSchemaGenerator** — annotations used by models; planned: generate schema so Database avoids reflection.
- **GeoMap** — osmdroid wrapper + map/location utilities (offline map files; else OpenStreetMap online tiles; no Mapbox).
- **Utils** — location service, file manager, DateTimeUtility, etc.

## Build facts (as of 2026-11-03)
- Gradle 9.6.0 wrapper, AGP 9.4.1, version catalog at `gradle/libs.versions.toml` (used by app only so far).
- app: minSdk 29, targetSdk 37, Java 11, Kotlin DSL. Modules: Groovy `build.gradle`, compileSdk 35, targetSdk 33
  (TDS none), minSdk 24 (TDS 26), Java 8 (TDS/Schema Java 11).
- App variants: flavor `training` (login screen has a "Training Mode" button: no account, dummy assignments, app id
  suffix `.training`) or `production`, times `debug` or `release`. Modules read the mode from `TdsConfig` (Utils).
- Build: `./gradlew :app:assembleTrainingDebug` · Lint: `./gradlew :<Module>:lintDebug` · Tests: `./gradlew test`

## Rules for changes
0. Follow `docs/CODING_STYLE.md` for all new/changed code; apply it to touched lines only.
1. Language: **Java** (no Kotlin unless a decision in `docs/DECISIONS.md` says otherwise).
2. One task per change; one fix = one test = one commit. Reference the audit § in the commit message, e.g.
   `fix(database): keep NULL for boxed types (§3.6)`.
3. Do not change public API used by existing apps (e.g. LFS) without noting it in DECISIONS.md and deprecating first.
4. Never lose or corrupt collected survey data: DB changes need migrations, never drop tables. After changing a model,
   increase that model's `@Table(version)` by one; type changes and renames need `onMigrateDatabase(…)` in the app manifest.
5. No secrets, tokens, or keys in source — these repos are public.
6. No new static mutable global state. Close cursors/streams with try-with-resources.
7. Don't swallow exceptions silently; don't call `System.exit`.
8. Big changes: propose a plan first and wait for approval before editing.
9. After a change: build, run tests, and report what was verified and what wasn't.
10. Update the ROADMAP status log, the audit finding status and the matching topic when a task is done.

## Working notes for Claude
- Work in this folder directly. Each submodule is its own git repo — commit inside the submodule, then update the
  pointer here (stage only that submodule). Commits use the user's identity (as all earlier commits):
  `git -c "user.name=Muhammad Zubair" -c user.email=muhzubairali@gmail.com commit …` plus the Co-Authored-By line.
- Builds go through `../tools/watch.bat` (it must be running): `bash ../tools/out/claude-build.sh main tds-dev-app build
  "<gradle tasks>"`. The session needs **delete permission** in the workspace folder, else the build script reads a
  stale status and git leaves lock files. Details: `docs/topics/build-and-tools.md`.
- Files on disk use CRLF (Windows checkout) while the repositories store LF: convert edited files with
  `sed -i 's/\r$//'` before committing from the Linux shell, or the diff covers every line.
- Let the user know about better ideas, bad practice found, choices to make (give options), and keep context current.
