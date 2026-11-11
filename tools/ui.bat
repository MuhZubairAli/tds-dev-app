@echo off
rem Drives the running app for manual UI checks. Reads tools\ui-steps.txt; each line is either
rem   shot NAME        -> saves tools\out\NAME.png
rem   wait SECONDS
rem   start            -> starts the app (splash screen)
rem   startdemo        -> starts the debug-only survey demo (dummy household)
rem   stop             -> force-stops the app
rem   dump NAME        -> saves the screen's view tree to tools\out\NAME.xml (texts and bounds, to find tap positions)
rem   pulllog          -> copies the app's error log to tools\out\tds_logs.log (ExceptionReporter)
rem   push FILE        -> copies tools\out\FILE to the device Download folder
rem   pulldl FILE      -> copies FILE from the device Download folder to tools\out
rem   devices          -> lists connected devices in tools\out\ui.log (reads only)
rem   anything else    -> passed to "adb shell" (e.g. input tap 100 200); do not use | or > in steps
setlocal
call "%~dp0_env.bat"
>"%OUTDIR%\ui.status" echo RUNNING
echo. > "%OUTDIR%\ui.log"
rem Steps only ever run on the emulator (see _device.bat); a connected phone or tablet is never touched.
call "%~dp0_device.bat"
if errorlevel 1 (echo No emulator - steps not run >> "%OUTDIR%\ui.log" & >"%OUTDIR%\ui.status" echo EXIT=2 & exit /b 2)
for /f "usebackq tokens=1,* delims= " %%A in ("%~dp0ui-steps.txt") do call :step "%%A" "%%B"
rem The error log only from a device still connected (a device that went away would make adb wait for it).
set "UP="
for /f %%G in ('"%ADB%" get-state 2^>nul') do if "%%G"=="device" set "UP=1"
if defined UP "%ADB%" logcat -d -t 300 *:E > "%OUTDIR%\logcat.log" 2>&1
>"%OUTDIR%\ui.status" echo EXIT=0
exit /b 0
:step
set "CMD=%~1"
set "ARG=%~2"
if /i "%CMD%"=="shot" ("%ADB%" exec-out screencap -p > "%OUTDIR%\%ARG%.png" & exit /b 0)
if /i "%CMD%"=="wait" (timeout /t %ARG% /nobreak >nul & exit /b 0)
if /i "%CMD%"=="start" ("%ADB%" shell am start -n %APP_START% >> "%OUTDIR%\ui.log" 2>&1 & exit /b 0)
if /i "%CMD%"=="startdemo" ("%ADB%" shell am start -n %APP_ID%/pk.gov.pbs.tds_dev.debug.DemoSurveyLauncherActivity >> "%OUTDIR%\ui.log" 2>&1 & exit /b 0)
if /i "%CMD%"=="stop" ("%ADB%" shell am force-stop %APP_ID% >> "%OUTDIR%\ui.log" 2>&1 & exit /b 0)
if /i "%CMD%"=="dump" goto dump
if /i "%CMD%"=="pulllog" ("%ADB%" pull "/sdcard/Android/data/%APP_ID%/files/logs/tds_logs.log" "%OUTDIR%\tds_logs.log" >> "%OUTDIR%\ui.log" 2>&1 & exit /b 0)
if /i "%CMD%"=="push" ("%ADB%" push "%OUTDIR%\%ARG%" /sdcard/Download/ >> "%OUTDIR%\ui.log" 2>&1 & exit /b 0)
if /i "%CMD%"=="pulldl" ("%ADB%" pull "/sdcard/Download/%ARG%" "%OUTDIR%\%ARG%" >> "%OUTDIR%\ui.log" 2>&1 & exit /b 0)
if /i "%CMD%"=="devices" ("%ADB%" devices -l >> "%OUTDIR%\ui.log" 2>&1 & exit /b 0)
echo %CMD% %ARG% >> "%OUTDIR%\ui.log"
"%ADB%" shell %CMD% %ARG% >> "%OUTDIR%\ui.log" 2>&1
exit /b 0
:dump
"%ADB%" shell uiautomator dump /sdcard/tds-ui.xml >> "%OUTDIR%\ui.log" 2>&1
"%ADB%" pull /sdcard/tds-ui.xml "%OUTDIR%\%ARG%.xml" >> "%OUTDIR%\ui.log" 2>&1
exit /b 0
