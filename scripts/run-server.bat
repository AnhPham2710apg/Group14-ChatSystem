@echo off
title Group 14 - Chat Server
cd /d "%~dp0\.."
echo =======================================================
echo KHOI DONG SERVER SOCKET (config.properties)
echo =======================================================
java -cp "bin;src/main/resources;lib\*;target\dependency\*" com.group14.server.ServerMain
pause
