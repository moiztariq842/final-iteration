@echo off
REM ========================================================
REM Compiles src\main\java and src\test\java, then runs all JUnit 5 tests.
REM Business and screen tests need no database: they use stub DAOs (StubDAOFactory).
REM ========================================================
setlocal
cd /d "%~dp0"

call "%~dp0build.bat"
if errorlevel 1 exit /b 1

if exist bin-test rd /s /q bin-test
mkdir bin-test

powershell -NoProfile -Command "(Get-ChildItem -Recurse -Filter *.java src\test\java | Resolve-Path -Relative) -replace '\\', '/' | Out-File -Encoding ASCII test_sources.txt"
javac -encoding UTF-8 -source 1.8 -target 1.8 -cp "bin;lib\*" -d bin-test @test_sources.txt
set STATUS=%ERRORLEVEL%
del test_sources.txt

if %STATUS% NEQ 0 (
    echo [ERROR] Test compilation failed.
    exit /b %STATUS%
)

REM The MySQL DAO tests use the separate database persian_app_test, never the real persian_app.
REM If MySQL is not running they are skipped, so the other tests still pass.
java -Dfile.encoding=UTF-8 -DDB_NAME=persian_app_test -cp "lib\junit-platform-console-standalone-1.10.2.jar;lib\mysql-connector-j-8.3.0.jar;bin;bin-test" org.junit.platform.console.ConsoleLauncher --scan-class-path --disable-banner
