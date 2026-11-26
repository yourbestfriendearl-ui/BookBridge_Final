@echo off
cd /d "%~dp0"
call setup-driver.bat
if errorlevel 1 goto fail
if not exist dist\BookBridge_Final.jar call build.bat
if errorlevel 1 goto fail
java -jar dist\BookBridge_Final.jar %*
if errorlevel 1 goto fail
exit /b 0
:fail
echo Launch failed. See the message above and README.pdf.
pause
exit /b 1
