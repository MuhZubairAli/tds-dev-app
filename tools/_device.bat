@echo off
rem Selects the PBS_Tablet emulator (emulator-5554) for every following adb / Gradle command, starting it if needed,
rem and waits until it has fully booted. It NEVER uses a real phone or tablet: if the selected device is not an
rem emulator it stops with an error, so test builds and taps can never reach a device with real data.
rem Callers must stop when this returns an error (errorlevel 1).
rem Call WITHOUT output redirection: the emulator inherits our handles and would lock any log file.
set "ANDROID_SERIAL=emulator-5554"
"%ADB%" start-server >nul 2>&1
set "EMU_UP="
for /f "skip=1 tokens=1,2" %%A in ('"%ADB%" devices') do if "%%A"=="emulator-5554" if "%%B"=="device" set "EMU_UP=1"
if defined EMU_UP goto booted_check
echo Starting emulator PBS_Tablet
start "TDS emulator" /min cmd /c ""%EMU%" -avd PBS_Tablet -no-boot-anim -no-snapshot-save >nul 2>&1"
set /a TRIES=0
:waitattach
set "EMU_UP="
for /f "skip=1 tokens=1,2" %%A in ('"%ADB%" devices') do if "%%A"=="emulator-5554" if "%%B"=="device" set "EMU_UP=1"
if defined EMU_UP goto booted_check
set /a TRIES+=1
if %TRIES% GEQ 90 (echo Emulator did not start & exit /b 1)
timeout /t 2 /nobreak >nul
goto waitattach
:booted_check
rem Safety: emulators report ro.kernel.qemu=1 (or ro.boot.qemu=1); real devices do not.
set "IS_EMU="
for /f %%Q in ('"%ADB%" -s emulator-5554 shell getprop ro.kernel.qemu 2^>nul') do if "%%Q"=="1" set "IS_EMU=1"
for /f %%Q in ('"%ADB%" -s emulator-5554 shell getprop ro.boot.qemu 2^>nul') do if "%%Q"=="1" set "IS_EMU=1"
if not defined IS_EMU (echo REFUSED: emulator-5554 is not an emulator - nothing was installed or tapped & exit /b 1)
set /a TRIES=0
:waitboot
for /f %%B in ('"%ADB%" -s emulator-5554 shell getprop sys.boot_completed 2^>nul') do if "%%B"=="1" goto ready
set /a TRIES+=1
if %TRIES% GEQ 90 (echo Boot timeout & exit /b 1)
timeout /t 2 /nobreak >nul
goto waitboot
:ready
echo Device ready (emulator-5554)
rem Animations are turned off only for the on-device tests (androidtest.bat sets DK_NO_ANIM=1); for running the
rem app and UI checks they stay at normal speed so they look as they will on a real phone.
set "ANIM=1"
if "%DK_NO_ANIM%"=="1" set "ANIM=0"
set "DK_NO_ANIM="
"%ADB%" shell settings put global window_animation_scale %ANIM%
"%ADB%" shell settings put global transition_animation_scale %ANIM%
"%ADB%" shell settings put global animator_duration_scale %ANIM%
rem A freshly booted emulator shows the lock screen; dismiss it so the app is visible.
"%ADB%" shell wm dismiss-keyguard >nul 2>&1
exit /b 0
