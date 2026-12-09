@echo off
rem Builds the three Iteration 4 artifacts, runs the verification suite and leaves the jars in build\dist.
rem Exit code 0 = everything passed. Requires a JDK (javac and jar on the PATH).
setlocal
set HERE=%~dp0
set ROOT=%HERE%..
set BUILD=%HERE%build
set DIST=%BUILD%\dist
set JUNIT=%ROOT%\persian-client\lib\junit-platform-console-standalone-1.10.2.jar
set MYSQL=%ROOT%\persian-server\lib\mysql-connector-j-8.3.0.jar

if exist "%BUILD%" rmdir /s /q "%BUILD%"
mkdir "%BUILD%\contract" "%BUILD%\server" "%BUILD%\client" "%BUILD%\verify" "%DIST%" || goto :fail

echo == 1/4 persian-contract
dir /s /b "%ROOT%\persian-contract\src\main\java\*.java" > "%BUILD%\contract-sources.txt"
javac -encoding UTF-8 -d "%BUILD%\contract" @"%BUILD%\contract-sources.txt" || (echo persian-contract does not compile & goto :fail)
jar --create --file "%DIST%\persian-contract.jar" -C "%BUILD%\contract" . || goto :fail

echo == 2/4 persian-server
dir /s /b "%ROOT%\persian-server\src\main\java\*.java" > "%BUILD%\server-sources.txt"
javac -encoding UTF-8 -cp "%BUILD%\contract;%MYSQL%" -d "%BUILD%\server" @"%BUILD%\server-sources.txt" || (echo persian-server does not compile & goto :fail)
jar --create --file "%DIST%\persian-server.jar" --main-class edu.persianlearningapp.server.ServerMain -C "%BUILD%\server" . || goto :fail

echo == 3/4 persian-client
dir /s /b "%ROOT%\persian-client\src\main\java\*.java" > "%BUILD%\client-sources.txt"
javac -encoding UTF-8 -cp "%BUILD%\contract" -d "%BUILD%\client" @"%BUILD%\client-sources.txt" 2> "%BUILD%\client-errors.txt" || (echo persian-client does not compile. Apply iteration4-compile-fixes.patch first, see DEPLOYMENT.md & goto :fail)
jar --create --file "%DIST%\persian-client.jar" --main-class edu.persianlearningapp.client.ClientMain -C "%BUILD%\client" . || goto :fail

echo == 4/4 verification suite
dir /s /b "%HERE%src\test\java\*.java" > "%BUILD%\verify-sources.txt"
set CP=%BUILD%\contract;%BUILD%\server;%BUILD%\client;%MYSQL%
javac -encoding UTF-8 -cp "%CP%;%JUNIT%" -d "%BUILD%\verify" @"%BUILD%\verify-sources.txt" || (echo verification tests do not compile & goto :fail)
java -jar "%JUNIT%" -cp "%CP%;%BUILD%\verify" --scan-classpath "%BUILD%\verify" --details=tree --reports-dir "%BUILD%\reports" --disable-banner
if errorlevel 1 goto :fail
echo Artifacts: %DIST%
exit /b 0

:fail
echo BUILD OR TESTS FAILED
exit /b 1
