# build-and-tools — building and running TDS

**Summary:** Claude's shell cannot run Gradle; builds go through `../tools/watch.bat` on the user's PC. Shared with the
other projects (`../domain/topics/devices-and-tools.md`).

- `bash ../tools/out/claude-build.sh main tds-dev-app build "<tasks>"` writes `../tools/project.txt`
  (`tds-dev-app pk.gov.pbs.tds_dev.training`), the tasks and a request; `watch.bat` must be running. Default tasks (no
  task file): `:app:assembleTrainingDebug` + unit tests of Utils, Database, FormBuilder, TDS and the app.
- The script deletes `../tools/out/build.status` first: without delete permission in the workspace folder it reads a
  stale status and reports a build that never ran (seen 2026-12-15). Check that `build.log` names your tasks.
- Git: each module is a submodule; commit inside, then update the pointer here staging only that submodule. Use the
  user's identity (`-c user.name=… -c user.email=…`), as all commits do. Files are CRLF on disk, LF in the
  repositories: strip `\r` from edited files before committing from Linux.
- Devices: emulator `PBS_Tablet`; see `../domain/topics/devices-and-tools.md` (T80 / Lenovo rules).

## History
- 2026-12-15: created (GeoMap Mapbox removal: stale-status and CRLF pitfalls found).
