@echo off
setlocal
cd /d "%~dp0"

set "JAVA_CMD=java"
if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
    set "JAVA_CMD=C:\Program Files\Java\jdk-21\bin\java.exe"
)

call compile.bat
if not "%ERRORLEVEL%"=="0" exit /b %ERRORLEVEL%

echo ==============================================
echo Running JUnit 5 Automated Test Suite...
echo ==============================================

"%JAVA_CMD%" -jar "lib\junit-platform-console-standalone-1.11.0.jar" execute --class-path "target\classes;target\test-classes;lib\commons-csv-1.10.0.jar;lib\gson-2.11.0.jar" --scan-class-path
exit /b %ERRORLEVEL%
