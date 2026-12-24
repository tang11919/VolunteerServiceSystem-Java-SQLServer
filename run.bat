@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

if not exist out mkdir out
if exist sources.txt del /q sources.txt

for /r "src\main\java" %%f in (*.java) do (
    set "sourcePath=%%f"
    echo "!sourcePath:\=/!" >> sources.txt
)

echo [Volunteer System] Compiling...
javac -encoding UTF-8 -cp "lib\*" -d out @sources.txt
if errorlevel 1 (
    echo.
    echo [ERROR] Compilation failed. Please confirm JDK and lib\mssql-jdbc jar exist.
    pause
    exit /b 1
)

if exist "src\main\resources\db.properties" (
    copy /y "src\main\resources\db.properties" "out\db.properties" >nul
)

echo [Volunteer System] Starting...
java -Dfile.encoding=UTF-8 -cp "out;lib\*" com.volunteer.Main

if errorlevel 1 (
    echo.
    echo [ERROR] Program exited with an error. Check SQL Server and db.properties.
    pause
)

endlocal
