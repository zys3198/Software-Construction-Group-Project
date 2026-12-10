@echo off
cd /d "%~dp0"
set "JAR="
for %%f in (lowcarbon-campus-*.jar) do (
    if not defined JAR set "JAR=%%f"
)
if not defined JAR (
    echo lowcarbon-campus-*.jar not found next to this script.
    pause
    exit /b 1
)
set "JAVA_VERSION="
for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do (
    if not defined JAVA_VERSION set "JAVA_VERSION=%%v"
)
if not defined JAVA_VERSION (
    echo Java not found. Install JRE 17 or newer and add it to PATH.
    pause
    exit /b 1
)
set "JAVA_VERSION=%JAVA_VERSION:"=%"
for /f "tokens=1 delims=." %%m in ("%JAVA_VERSION%") do set "JAVA_MAJOR=%%m"
if "%JAVA_MAJOR%"=="1" for /f "tokens=2 delims=." %%m in ("%JAVA_VERSION%") do set "JAVA_MAJOR=%%m"
if not defined JAVA_MAJOR (
    echo Unable to determine Java version: %JAVA_VERSION%
    pause
    exit /b 1
)
if %JAVA_MAJOR% LSS 17 (
    echo Java 17 or newer is required, found: %JAVA_VERSION%
    pause
    exit /b 1
)
java -jar "%JAR%"
if errorlevel 1 pause
