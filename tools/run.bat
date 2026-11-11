@echo off
rem Installs the training debug APK and launches the app: on a connected physical device when there is one,
rem otherwise on the emulator (started if needed). Captures a screenshot and the error log.
rem On a physical device the app's own data is first copied to tools\out\device-backup-<time>\ (when the installed
rem app allows it), because the new version may upgrade the database. The install is an update: data is kept, and
rem nothing is ever uninstalled (if the installed app is signed differently the install fails and nothing changes).
call "%~dp0_env.bat"
>"%OUTDIR%\run.status" echo RUNNING
call "%~dp0_target.bat"
if errorlevel 1 (>"%OUTDIR%\run.status" echo EXIT=2 & exit /b 2)
if not "%DK_PHYSICAL%"=="1" goto install
for /f %%t in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss"') do set "STAMP=%%t"
set "BK=%OUTDIR%\device-backup-%STAMP%"
mkdir "%BK%" >nul 2>&1
"%ADB%" exec-out run-as %APP_ID% tar -cf - databases shared_prefs files > "%BK%\app-data.tar" 2>nul
for %%F in ("%BK%\app-data.tar") do if %%~zF LSS 1024 (echo No backup copy possible - the installed app does not allow it > "%BK%\README.txt")
echo Backup: %BK% > "%OUTDIR%\inst.log"
:install
pushd "%ROOT%"
call gradlew.bat :app:install%VARIANT% --console=plain >> "%OUTDIR%\inst.log" 2>&1
set RC=%ERRORLEVEL%
popd
"%ADB%" logcat -c
"%ADB%" shell am start -n %APP_START% >> "%OUTDIR%\inst.log" 2>&1
timeout /t 6 /nobreak >nul
"%ADB%" exec-out screencap -p > "%OUTDIR%\screen.png"
"%ADB%" logcat -d -t 400 *:E > "%OUTDIR%\logcat.log" 2>&1
if "%DK_PHYSICAL%"=="1" (echo DEVICE=%DK_MODEL% >> "%OUTDIR%\inst.log") else (echo DEVICE=emulator >> "%OUTDIR%\inst.log")
>"%OUTDIR%\run.status" echo EXIT=%RC%
exit /b %RC%
