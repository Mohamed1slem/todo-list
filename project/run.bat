@echo off
setlocal
cd /d "%~dp0"

set "JAVA_CMD=java"
if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
    set "JAVA_CMD=C:\Program Files\Java\jdk-21\bin\java.exe"
)

if not exist "target\classes\com\todolist\Main.class" (
    call compile.bat
    if not "%ERRORLEVEL%"=="0" exit /b %ERRORLEVEL%
)

"%JAVA_CMD%" -cp "target\classes;lib\commons-csv-1.10.0.jar;lib\gson-2.11.0.jar" com.todolist.Main
