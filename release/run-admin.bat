@echo off
setlocal
set "CHAT_LLM_KEY="
set "CHAT_SMTP_PASSWORD="
set "CHAT_SMTP_USER="
set "CHAT_SMTP_HOST="
set "CHAT_SMTP_PORT="
set "CHAT_TEST_INBOX="
set "CHAT_LLM_MODEL="
set "CHAT_LLM_ENDPOINT="
set "CHAT_SERVER_SECRET_STORE="
rem R01 (#132): chay tu thu muc release, doc config.properties va certs\ canh JAR.
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java"
"%JAVA%" -jar ChatAdmin.jar %*
set "RESULT=%ERRORLEVEL%"
if not "%RESULT%"=="0" pause
exit /b %RESULT%
