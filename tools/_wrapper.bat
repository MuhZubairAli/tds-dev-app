@echo off
rem Generates the Gradle wrapper from a locally cached Gradle 9.6.0 distribution.
set "GDIST="
for /d %%D in ("%USERPROFILE%\.gradle\wrapper\dists\gradle-9.6.0-bin\*") do set "GDIST=%%D\gradle-9.6.0"
if "%GDIST%"=="" (echo Gradle 9.6.0 distribution not found in cache & exit /b 1)
set "WTMP=%TEMP%\dk-wrapper"
if exist "%WTMP%" rmdir /s /q "%WTMP%"
mkdir "%WTMP%"
echo rootProject.name = "w"> "%WTMP%\settings.gradle"
pushd "%WTMP%"
call "%GDIST%\bin\gradle.bat" wrapper --gradle-version 9.6.0 --distribution-type bin --no-daemon
popd
copy /y "%WTMP%\gradlew" "%ROOT%\gradlew" >nul
copy /y "%WTMP%\gradlew.bat" "%ROOT%\gradlew.bat" >nul
if not exist "%ROOT%\gradle\wrapper" mkdir "%ROOT%\gradle\wrapper"
copy /y "%WTMP%\gradle\wrapper\*" "%ROOT%\gradle\wrapper\" >nul
exit /b 0
