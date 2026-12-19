@echo off
REM CampusPulse launcher for Windows. Double-click or run .\run.cmd in PowerShell.
cd /d "%~dp0"
if not exist local.properties (
  if "%DB_PASSWORD%"=="" (
    echo.
    echo No local.properties file and no DB_PASSWORD set.
    set /p DB_PASSWORD=Enter your MySQL root password ^(used for this run only^): 
  )
)
call mvnw.cmd spring-boot:run
