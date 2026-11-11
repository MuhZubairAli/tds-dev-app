@echo off
rem Runs instrumented (on-device) tests. Log: tools\out\androidtest.log
call "%~dp0_env.bat"
>"%OUTDIR%\androidtest.status" echo RUNNING
rem Only ever the emulator (see _device.bat); stop if it is not available.
set "DK_NO_ANIM=1"
call "%~dp0_device.bat"
if errorlevel 1 (>"%OUTDIR%\androidtest.status" echo EXIT=2 & exit /b 2)
pushd "%ROOT%"
call gradlew.bat connected%VARIANT%AndroidTest --console=plain > "%OUTDIR%\androidtest.log" 2>&1
set RC=%ERRORLEVEL%
popd
>"%OUTDIR%\androidtest.status" echo EXIT=%RC%
exit /b %RC%
