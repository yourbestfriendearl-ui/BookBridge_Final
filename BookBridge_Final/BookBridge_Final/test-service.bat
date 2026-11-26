@echo off
cd /d "%~dp0"
call build.bat
if errorlevel 1 exit /b 1
java -cp build\classes bookbridge.test.ServiceTest
if errorlevel 1 exit /b 1
exit /b %errorlevel%
