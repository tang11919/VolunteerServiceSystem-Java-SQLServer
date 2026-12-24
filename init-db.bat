@echo off
setlocal
cd /d "%~dp0"

echo [Volunteer System] Initializing SQL Server database...
echo Server: localhost, Authentication: Windows integrated security (-E)
echo.

sqlcmd -E -S localhost -b -i "%~dp0sql\init.sql"

if errorlevel 1 (
    echo.
    echo [ERROR] Database initialization failed.
    echo If your SQL Server is a named instance, run manually:
    echo sqlcmd -E -S "localhost\SQLEXPRESS" -i "sql\init.sql"
    pause
    exit /b 1
)

echo.
echo [OK] Database VolunteerServiceDB is ready.
pause
endlocal
