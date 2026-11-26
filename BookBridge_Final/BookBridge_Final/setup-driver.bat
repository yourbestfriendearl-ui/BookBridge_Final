@echo off
cd /d "%~dp0"
if not exist lib mkdir lib
if exist lib\h2-2.3.232.jar goto verify
echo Downloading H2 2.3.232 from Maven Central. Internet is needed once.
powershell -NoProfile -Command "$ErrorActionPreference='Stop'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/com/h2database/h2/2.3.232/h2-2.3.232.jar' -OutFile 'lib/h2-2.3.232.jar.part'; Move-Item 'lib/h2-2.3.232.jar.part' 'lib/h2-2.3.232.jar' -Force"
if errorlevel 1 exit /b 1
:verify
java -cp lib\h2-2.3.232.jar org.h2.tools.Shell -help >nul
if errorlevel 1 echo Driver is missing or invalid. Download the official H2 JAR into lib and retry.
exit /b %errorlevel%
