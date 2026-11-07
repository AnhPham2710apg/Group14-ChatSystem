@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0javafx.ps1" -App Admin
exit /b %ERRORLEVEL%
