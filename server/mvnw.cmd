@echo off
setlocal

set "MAVEN_VERSION=3.9.11"
set "MAVEN_CACHE=%USERPROFILE%\.m2\wrapper\dists"
set "MAVEN_HOME=%MAVEN_CACHE%\apache-maven-%MAVEN_VERSION%"
set "MAVEN_CMD=%MAVEN_HOME%\bin\mvn.cmd"

if not exist "%MAVEN_CMD%" (
    echo Downloading Apache Maven %MAVEN_VERSION%...
    powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0.mvn\wrapper\download-maven.ps1" -Version "%MAVEN_VERSION%" -Destination "%MAVEN_CACHE%"
    if errorlevel 1 exit /b 1
)

call "%MAVEN_CMD%" -f "%~dp0pom.xml" %*
exit /b %ERRORLEVEL%
