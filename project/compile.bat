@echo off
setlocal
cd /d "%~dp0"

set "JAVAC_CMD=javac"
if exist "C:\Program Files\Java\jdk-21\bin\javac.exe" (
    set "JAVAC_CMD=C:\Program Files\Java\jdk-21\bin\javac.exe"
)

echo ==============================================
echo Compiling Main and Test Sources (JDK 21)...
echo ==============================================

if not exist "target\classes" mkdir "target\classes"
if not exist "target\test-classes" mkdir "target\test-classes"

powershell -NoProfile -Command "Get-ChildItem -Recurse -Filter *.java 'src\main\java' | Resolve-Path -Relative | Set-Content -Encoding ASCII '%TEMP%\mcldp_main_sources.txt'"
"%JAVAC_CMD%" -encoding UTF-8 -d "target\classes" -cp "lib\commons-csv-1.10.0.jar;lib\gson-2.11.0.jar" @"%TEMP%\mcldp_main_sources.txt"
set "MAIN_ERR=%ERRORLEVEL%"
del /q "%TEMP%\mcldp_main_sources.txt" 2>nul

if not "%MAIN_ERR%"=="0" (
    echo [ERROR] Main compilation failed.
    exit /b %MAIN_ERR%
)

powershell -NoProfile -Command "Get-ChildItem -Recurse -Filter *.java 'src\test\java' | Resolve-Path -Relative | Set-Content -Encoding ASCII '%TEMP%\mcldp_test_sources.txt'"
"%JAVAC_CMD%" -encoding UTF-8 -d "target\test-classes" -cp "target\classes;lib\commons-csv-1.10.0.jar;lib\gson-2.11.0.jar;lib\junit-platform-console-standalone-1.11.0.jar" @"%TEMP%\mcldp_test_sources.txt"
set "TEST_ERR=%ERRORLEVEL%"
del /q "%TEMP%\mcldp_test_sources.txt" 2>nul

if not "%TEST_ERR%"=="0" (
    echo [ERROR] Test compilation failed.
    exit /b %TEST_ERR%
)

echo [SUCCESS] Compilation finished cleanly.
exit /b 0
