@echo off
rem Starts the Swing client. Usage: run-client.bat [server-host] [registry-port]
rem   e.g.  run-client.bat 192.168.1.20 1099      (leave out the arguments to use client.properties)
set DIST=%~dp0build\dist
set HOSTARG=
set PORTARG=
if not "%~1"=="" set HOSTARG=-Dserver.host=%~1
if not "%~2"=="" set PORTARG=-Dserver.registryPort=%~2
java %HOSTARG% %PORTARG% -cp "%DIST%\persian-client.jar;%DIST%\persian-contract.jar" edu.persianlearningapp.client.ClientMain
