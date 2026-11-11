# tools: build and test helpers (Windows)

Scripts that let Claude build, run and check the app on your computer. They always use the
**training debug** variant (`_env.bat`: `VARIANT`, `APP_ID`).

## How it works

1. You keep `watch.bat` open in its own window.
2. Claude writes one word into `tools\out\request.txt`: `build`, `run`, `ui` or `androidtest`.
3. `watch.bat` runs the matching script. Logs and results go to `tools\out\` (not in git).

| Script | What it does | Result in `tools\out\` |
|---|---|---|
| `build.bat` | Builds the APK and runs the unit tests of Utils, FormBuilder, TDS and app | `build.log`, `build.status` |
| `run.bat` | Installs and starts the app (a connected device if any, else the emulator) | `inst.log`, `screen.png`, `logcat.log` |
| `ui.bat` | Runs the steps in `ui-steps.txt` on the emulator only (taps, screenshots, view dumps) | `ui.log`, `*.png`, `*.xml` |
| `androidtest.bat` | Runs on-device tests on the emulator | `androidtest.log` |
| `install.bat` | For you: pick a device and install the last build | |
| `alert.bat` | For you: plays a sound when `watch.bat` is stuck or Claude leaves a message | |

Files starting with `_` are shared parts used by the others. The emulator is the AVD
`PBS_Tablet` (`_device.bat`). UI steps and on-device tests never touch a real device.
