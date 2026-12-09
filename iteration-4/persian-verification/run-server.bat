@echo off
rem Starts the RMI server. Run it from the folder that holds db.properties, config.properties and server.properties.
rem Usage: run-server.bat [hostname-clients-will-use]   e.g.  run-server.bat 192.168.1.20
set DIST=%~dp0build\dist
set MYSQL=%~dp0..\persian-server\lib\mysql-connector-j-8.3.0.jar
set HOSTARG=
if not "%~1"=="" set HOSTARG=-Drmi.hostname=%~1
java %HOSTARG% -cp "%DIST%\persian-server.jar;%DIST%\persian-contract.jar;%MYSQL%" edu.persianlearningapp.server.ServerMain
