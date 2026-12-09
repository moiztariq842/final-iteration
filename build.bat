@echo off
REM ========================================================
REM Compiles the application (src\main\java) into bin\
REM Target: Java 8 (same as the lab / Eclipse JavaSE-1.8)
REM ========================================================
setlocal
cd /d "%~dp0"

if exist bin rd /s /q bin
mkdir bin

powershell -NoProfile -Command "(Get-ChildItem -Recurse -Filter *.java src\main\java | Resolve-Path -Relative) -replace '\\', '/' | Out-File -Encoding ASCII sources.txt"
javac -encoding UTF-8 -source 1.8 -target 1.8 -cp "lib\*" -d bin @sources.txt
set STATUS=%ERRORLEVEL%
del sources.txt

if %STATUS% NEQ 0 (
    echo [ERROR] Compilation failed.
    exit /b %STATUS%
)
echo [SUCCESS] Build completed.
