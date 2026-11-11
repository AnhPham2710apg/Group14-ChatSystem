@echo off
setlocal
cd /d "%~dp0\.."
if not exist "bin" mkdir bin
set "JAVAFX_PREVIEW_PATH=%~dp0..\..\javafx-preview-deps"
if defined JAVAFX_HOME (
    set "JAVAFX_PREVIEW_PATH=%JAVAFX_HOME%\lib"
) else if exist "%JAVAFX_PREVIEW_PATH%\javafx-graphics-21.0.2-win.jar" (
    set "JAVAFX_PREVIEW_PATH=%JAVAFX_PREVIEW_PATH%;lib\javafx-sdk-21.0.2\lib\javafx.fxml.jar"
) else (
    set "JAVAFX_PREVIEW_PATH=lib\javafx-sdk-21.0.2\lib"
)
javac -encoding UTF-8 --module-path "%JAVAFX_PREVIEW_PATH%" --add-modules javafx.controls,javafx.fxml -d bin src\main\java\com\group14\common\ui\AppDialogs.java src\main\java\com\group14\common\ui\WindowSizing.java src\main\java\com\group14\user\controllers\SocialPreviewController.java src\main\java\com\group14\user\controllers\SpamReportDialogController.java src\main\java\com\group14\preview\khoa\SocialPreviewApp.java src\main\java\com\group14\preview\khoa\SocialPreviewLauncher.java
if errorlevel 1 exit /b 1
java --module-path "%JAVAFX_PREVIEW_PATH%" --add-modules javafx.controls,javafx.fxml -cp "bin;src\main\resources" com.group14.preview.khoa.SocialPreviewLauncher
exit /b %ERRORLEVEL%
