@echo off
rem R01 (#132): chay tu thu muc release, doc config.properties va certs\ canh JAR.
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java"
"%JAVA%" -jar ChatServer.jar %*
if errorlevel 1 pause
