@echo off
title Group 14 - Admin Management App (JavaFX Primer Theme)
cd /d "%~dp0\.."
echo =======================================================
echo KHOI DONG GIAO DIEN QUAN TRI VIEN (ADMIN) - NHOM 14
echo =======================================================
java --module-path "lib\javafx-sdk-21.0.2\lib" --add-modules javafx.controls,javafx.fxml -cp "bin;src/main/resources;lib\atlantafx-base-2.0.1.jar;lib\postgresql-42.7.2.jar" com.group14.admin.AdminLauncher
pause
