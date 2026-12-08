@echo off
setlocal
rem R01 (#132): chay tu thu muc release, doc config.properties va certs\ canh JAR.
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-server.ps1" %*
set "RESULT=%ERRORLEVEL%"
if not "%RESULT%"=="0" pause
exit /b %RESULT%
