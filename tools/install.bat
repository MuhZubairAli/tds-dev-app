@echo off
setlocal EnableDelayedExpansion
rem Installs the current training debug build (see APK in _env.bat, as last built; nothing is rebuilt)
rem on a device you pick, then starts the app. Lists connected phones/tablets and running emulators, and emulators
rem (AVDs) that are not running yet, which are started first. The install is an update: the app's data is kept and
rem nothing is uninstalled. On a real device the app's data is first copied to tools\out\device-backup-<time>\.
call "%~dp0_env.bat"
if not exist "%APK%" (echo No build found: %APK% & echo Build it first ^(build.bat^). & pause & exit /b 1)
for %%F in ("%APK%") do echo Build: %%~tF  ^(%%~zF bytes^)
"%ADB%" start-server >nul 2>&1

:menu
echo.
rem Forget the last list (a refresh can have fewer entries).
for /f "delims==" %%V in ('set SER 2^>nul') do set "%%V="
for /f "delims==" %%V in ('set AVD 2^>nul') do set "%%V="
echo Connected devices and emulators:
set /a N=0
set "RUNNING_AVDS= "
for /f "skip=1 tokens=1,2" %%A in ('"%ADB%" devices') do if "%%B"=="device" (
    set /a N+=1
    set "SER!N!=%%A"
    set "AVD!N!="
    set "MODEL="
    for /f "delims=" %%M in ('"%ADB%" -s %%A shell getprop ro.product.model 2^>nul') do set "MODEL=%%M"
    set "KIND=device"
    echo %%A | findstr /b /c:"emulator-" >nul && (
        set "KIND=emulator"
        for /f "delims=" %%V in ('"%ADB%" -s %%A emu avd name 2^>nul ^| findstr /v /x OK') do if not defined AVDNAME set "AVDNAME=%%V"
        if defined AVDNAME (set "MODEL=!AVDNAME!" & set "RUNNING_AVDS=!RUNNING_AVDS!!AVDNAME! ")
        set "AVDNAME="
    )
    echo   !N!^) !MODEL!  [!KIND! %%A]
)
set /a CONNECTED=N
if %CONNECTED%==0 echo   ^(none^)
echo.
echo Emulators not running ^(started when picked^):
set /a OFF=0
for /f "delims=" %%E in ('"%EMU%" -list-avds 2^>nul') do (
    echo !RUNNING_AVDS! | findstr /c:" %%E " >nul || (
        set /a N+=1
        set /a OFF+=1
        set "SER!N!="
        set "AVD!N!=%%E"
        echo   !N!^) %%E
    )
)
if %OFF%==0 echo   ^(none^)
echo.
echo   R^) refresh the list     Q^) quit
set "PICK="
set /p "PICK=Pick a number: "
if /i "%PICK%"=="q" exit /b 0
if /i "%PICK%"=="r" goto menu
if "%PICK%"=="" goto menu
set "SERIAL="
set "STARTAVD="
for /f "tokens=1" %%P in ("%PICK%") do (
    if defined SER%%P set "SERIAL=!SER%%P!"
    if defined AVD%%P set "STARTAVD=!AVD%%P!"
)
if not defined SERIAL if not defined STARTAVD (echo Not on the list: %PICK% & goto menu)

if defined SERIAL goto install
rem Start the emulator and wait for the new one to boot.
echo Starting %STARTAVD% ...
set "BEFORE= "
for /f "skip=1 tokens=1" %%A in ('"%ADB%" devices') do set "BEFORE=!BEFORE!%%A "
start "%STARTAVD%" /min cmd /c ""%EMU%" -avd %STARTAVD% -no-snapshot-save >nul 2>&1"
set /a TRIES=0
:waitnew
timeout /t 2 /nobreak >nul
for /f "skip=1 tokens=1,2" %%A in ('"%ADB%" devices') do if "%%B"=="device" (
    echo !BEFORE! | findstr /c:" %%A " >nul || set "SERIAL=%%A"
)
if defined SERIAL goto waitboot
set /a TRIES+=1
if %TRIES% GEQ 120 (echo The emulator did not start. & pause & exit /b 1)
goto waitnew
:waitboot
set /a TRIES=0
:bootloop
for /f %%B in ('"%ADB%" -s %SERIAL% shell getprop sys.boot_completed 2^>nul') do if "%%B"=="1" goto booted
set /a TRIES+=1
if %TRIES% GEQ 120 (echo Boot timeout. & pause & exit /b 1)
timeout /t 2 /nobreak >nul
goto bootloop
:booted
echo %STARTAVD% is ready (%SERIAL%)

:install
rem A real device (not an emulator): copy the app's data first, as the new version may upgrade the database.
set "IS_EMU="
for /f %%Q in ('"%ADB%" -s %SERIAL% shell getprop ro.kernel.qemu 2^>nul') do if "%%Q"=="1" set "IS_EMU=1"
for /f %%Q in ('"%ADB%" -s %SERIAL% shell getprop ro.boot.qemu 2^>nul') do if "%%Q"=="1" set "IS_EMU=1"
if defined IS_EMU goto doinstall
for /f %%t in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss"') do set "STAMP=%%t"
set "BK=%OUTDIR%\device-backup-%STAMP%"
mkdir "%BK%" >nul 2>&1
"%ADB%" -s %SERIAL% exec-out run-as %APP_ID% tar -cf - databases shared_prefs files > "%BK%\app-data.tar" 2>nul
for %%F in ("%BK%\app-data.tar") do if %%~zF LSS 1024 (echo No backup copy possible - the installed app does not allow it > "%BK%\README.txt") else (echo App data copied to %BK%)
:doinstall
"%ADB%" -s %SERIAL% shell wm dismiss-keyguard >nul 2>&1
echo Installing on %SERIAL% ...
"%ADB%" -s %SERIAL% install -r "%APK%"
if errorlevel 1 (echo Install failed - the app on the device was left as it was. & pause & exit /b 1)
"%ADB%" -s %SERIAL% shell am start -n %APP_START% >nul
echo Started the app on %SERIAL%.
echo.
set "AGAIN="
set /p "AGAIN=Install on another device? (y/N): "
if /i "%AGAIN%"=="y" goto menu
exit /b 0
