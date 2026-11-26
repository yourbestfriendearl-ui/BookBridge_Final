@echo off
cd /d "%~dp0"
java tools\Build.java
exit /b %errorlevel%
