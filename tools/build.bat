@echo off
rem Builds the training debug APK and runs the JVM unit tests of the modules and the app. Log: tools\out\build.log
call "%~dp0_env.bat"
>"%OUTDIR%\build.status" echo RUNNING
pushd "%ROOT%"
rem One-off: tools\out\build-tasks.txt (one line) runs those Gradle tasks instead (e.g. lintDebug); the file is removed.
set "TASKS=:app:assemble%VARIANT% :Utils:testDebugUnitTest :Database:testDebugUnitTest :FormBuilder:testDebugUnitTest :TDS:testDebugUnitTest :app:test%VARIANT%UnitTest"
if exist "%OUTDIR%\build-tasks.txt" (set /p TASKS=<"%OUTDIR%\build-tasks.txt" & del "%OUTDIR%\build-tasks.txt" >nul 2>&1)
call gradlew.bat %TASKS% --console=plain > "%OUTDIR%\build.log" 2>&1
set RC=%ERRORLEVEL%
popd
>"%OUTDIR%\build.status" echo EXIT=%RC%
exit /b %RC%
