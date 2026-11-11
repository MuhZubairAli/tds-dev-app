@echo off
rem Shared environment for the TDS helper scripts (Windows).
rem The scripts build and run ONE variant of the app: the training flavor, debug build.
set "VARIANT=TrainingDebug"
set "APP_ID=pk.gov.pbs.tds_dev.training"
set "APP_START=%APP_ID%/pk.gov.pbs.tds.activities.SplashActivity"
set "ROOT=%~dp0.."
for %%I in ("%ROOT%") do set "ROOT=%%~fI"
set "OUTDIR=%ROOT%\tools\out"
set "APK=%ROOT%\app\build\outputs\apk\training\debug\app-training-debug.apk"
if not exist "%OUTDIR%" mkdir "%OUTDIR%"
if "%ANDROID_HOME%"=="" set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
if exist "C:\Program Files\Android\Android Studio1\jbr\bin\java.exe" set "JAVA_HOME=C:\Program Files\Android\Android Studio1\jbr"
if "%JAVA_HOME%"=="" if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
rem No fixed device: scripts that need one choose it themselves (see ui.bat).
set "ANDROID_SERIAL="
set "EMU=%ANDROID_HOME%\emulator\emulator.exe"
if not exist "%ROOT%\local.properties" (
  set "SDKFWD=%ANDROID_HOME:\=/%"
  call echo sdk.dir=%%SDKFWD%%> "%ROOT%\local.properties"
)
if not exist "%ROOT%\gradlew.bat" call "%~dp0_wrapper.bat"
exit /b 0
