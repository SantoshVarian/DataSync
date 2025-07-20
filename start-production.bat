@echo off
REM DataSyncerX Production Startup Script
REM This script starts the application in production mode

echo =====================================
echo DataSyncerX Production Startup
echo =====================================
echo.

REM Check if required environment variables are set
if "%SNOWFLAKE_URL%"=="" (
    echo ERROR: SNOWFLAKE_URL environment variable not set
    echo Please configure all required environment variables before starting
    echo See PRODUCTION_DEPLOYMENT.md for details
    pause
    exit /b 1
)

if "%SNOWFLAKE_USERNAME%"=="" (
    echo ERROR: SNOWFLAKE_USERNAME environment variable not set
    pause
    exit /b 1
)

if "%SNOWFLAKE_PASSWORD%"=="" (
    echo ERROR: SNOWFLAKE_PASSWORD environment variable not set
    pause
    exit /b 1
)

echo Environment variables validated
echo.

REM Set production profile
set SPRING_PROFILES_ACTIVE=prod

echo Starting DataSyncerX Backend in Production Mode...
echo Profile: %SPRING_PROFILES_ACTIVE%
echo.

REM Navigate to backend directory
cd /d "%~dp0backend"

REM Start the Spring Boot application with production profile
mvn spring-boot:run -Dspring.profiles.active=prod

if errorlevel 1 (
    echo.
    echo ERROR: Failed to start DataSyncerX Backend
    echo Check the logs for details
    pause
    exit /b 1
)

echo.
echo DataSyncerX Backend started successfully
pause
