@echo off
REM ========================================================
REM Builds (if needed) and starts the application.
REM MySQL must be running; settings are in db.properties.
REM ========================================================
setlocal
cd /d "%~dp0"

if not exist "bin\edu\persianlearningapp\presentationlayer\App.class" (
    call "%~dp0build.bat"
    if errorlevel 1 (
        pause
        exit /b 1
    )
)

java -Dfile.encoding=UTF-8 -cp "bin;lib\*" edu.persianlearningapp.presentationlayer.App
