@echo off
rem Build agent for remote-assisted development. Keep this window open.
rem Polls tools\out\request.txt; when it contains one of: build, run, androidtest, ui
rem it runs the matching script in this folder and then removes the request.
rem Only these fixed project scripts can be triggered. Close the window to stop.
title TDS build agent
call "%~dp0_env.bat"
echo Watching %OUTDIR%\request.txt  (close this window to stop)
:loop
if exist "%OUTDIR%\request.txt" (
  set "REQ="
  set /p REQ=<"%OUTDIR%\request.txt"
  del "%OUTDIR%\request.txt"
  call :dispatch
)
timeout /t 3 /nobreak >nul
goto loop

:dispatch
for /f "tokens=1" %%R in ("%REQ%") do set "REQ=%%R"
echo [%date% %time%] request: %REQ%
if /i "%REQ%"=="build" call "%~dp0build.bat"
if /i "%REQ%"=="run" call "%~dp0run.bat"
if /i "%REQ%"=="androidtest" call "%~dp0androidtest.bat"
if /i "%REQ%"=="ui" call "%~dp0ui.bat"
echo [%date% %time%] done: %REQ%
exit /b 0
