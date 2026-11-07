@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0javafx.ps1" -CompileOnly
exit /b %ERRORLEVEL%
