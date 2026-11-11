@echo off
rem Picks the device to RUN the app on: a connected physical phone/tablet when there is one,
rem otherwise the PBS_Tablet emulator (started if needed, see _device.bat). Sets ANDROID_SERIAL and DK_PHYSICAL=1
rem for a real device. Only run.bat uses this; UI taps (ui.bat) and on-device tests (androidtest.bat) stay on the
rem emulator, because they tap through screens and can change data.
set "DK_PHYSICAL="
set "PHYS="
rem One-off override: a file tools\out\run-on-emulator.txt makes this run use the emulator (the file is removed).
if exist "%OUTDIR%\run-on-emulator.txt" (del "%OUTDIR%\run-on-emulator.txt" >nul 2>&1 & goto emulator)
"%ADB%" start-server >nul 2>&1
for /f "skip=1 tokens=1,2" %%A in ('"%ADB%" devices') do (
    if "%%B"=="device" if not defined PHYS (
        echo %%A | findstr /b /c:"emulator-" >nul || set "PHYS=%%A"
    )
)
if not defined PHYS goto emulator
rem A device that says it is an emulator (ro.kernel.qemu=1) is not treated as physical.
set "IS_EMU="
for /f %%Q in ('"%ADB%" -s %PHYS% shell getprop ro.kernel.qemu 2^>nul') do if "%%Q"=="1" set "IS_EMU=1"
if defined IS_EMU goto emulator
set "ANDROID_SERIAL=%PHYS%"
set "DK_PHYSICAL=1"
for /f "delims=" %%M in ('"%ADB%" -s %PHYS% shell getprop ro.product.model 2^>nul') do set "DK_MODEL=%%M"
echo Device ready (physical: %DK_MODEL% %PHYS%)
"%ADB%" -s %PHYS% shell wm dismiss-keyguard >nul 2>&1
exit /b 0
:emulator
call "%~dp0_device.bat"
exit /b %ERRORLEVEL%
