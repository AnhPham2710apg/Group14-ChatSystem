@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0preview-anh.ps1"
exit /b %ERRORLEVEL%
