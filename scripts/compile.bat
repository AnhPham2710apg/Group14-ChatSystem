@echo off
title Group 14 - Compile All Code (JavaFX + TLS + PostgreSQL)
cd /d "%~dp0\.."
echo =======================================================
echo DANG BIEN DICH TOAN BO HE THONG - NHOM 14
echo =======================================================
if not exist "bin" mkdir bin
javac --module-path "lib\javafx-sdk-21.0.2\lib" --add-modules javafx.controls,javafx.fxml -cp "lib\atlantafx-base-2.0.1.jar;lib\postgresql-42.7.2.jar" -d bin -sourcepath src\main\java src\main\java\com\group14\common\config\AppConfig.java src\main\java\com\group14\common\models\User.java src\main\java\com\group14\common\security\TLSUtil.java src\main\java\com\group14\server\ServerMain.java src\main\java\com\group14\admin\AdminApp.java src\main\java\com\group14\admin\AdminLauncher.java src\main\java\com\group14\admin\controllers\AdminDashboardController.java src\main\java\com\group14\user\UserApp.java src\main\java\com\group14\user\UserLauncher.java src\main\java\com\group14\user\controllers\MainChatController.java
if %ERRORLEVEL% EQU 0 (
    echo [THANH CONG] Toan bo ma nguon da duoc bien dich vao thu muc bin/!
) else (
    echo [THAT BAI] Co loi trong qua trinh bien dich.
)
pause
