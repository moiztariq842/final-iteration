@echo off
setlocal
rem The normal entry points read properties from the shortcut's working directory.
rem Scope database settings to the provisioned instance even on developer machines.
set "DB_HOST="
set "DB_PORT="
set "DB_NAME="
set "DB_USER="
set "DB_PASSWORD="

if /i "%~1"=="Server" (
    "%~dp0jre\bin\java.exe" -Dfile.encoding=UTF-8 -cp "%~dp0lib\*" edu.persianlearningapp.server.ServerMain
    if errorlevel 1 pause
) else (
    start "" "%~dp0jre\bin\javaw.exe" -Dfile.encoding=UTF-8 -cp "%~dp0lib\*" edu.persianlearningapp.presentationlayer.App
)
