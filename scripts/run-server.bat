@echo off
title Group 14 - Chat Server (TCP with TLS)
cd /d "%~dp0\.."
echo =======================================================
echo KHOI DONG SERVER SOCKET (PORT 8814 - TLS ENABLED)
echo =======================================================
java -cp "bin;src/main/resources;lib\*" com.group14.server.ServerMain
pause
