@echo off
setlocal

set "MAVEN_CMD="
if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" set "MAVEN_CMD=%MAVEN_HOME%\bin\mvn.cmd"

if not defined MAVEN_CMD (
    for /f "delims=" %%M in ('where.exe mvn.cmd 2^>nul') do (
        if /I not "%%~fM"=="%~f0" if not defined MAVEN_CMD set "MAVEN_CMD=%%~fM"
    )
)

if not defined MAVEN_CMD (
    echo Maven was not found. Install Maven and set MAVEN_HOME or add Maven to PATH.
    exit /b 127
)

call "%MAVEN_CMD%" -f "%~dp0server\pom.xml" %*
exit /b %ERRORLEVEL%
