@echo off
title DataSyncerX - Project Startup
color 0A

echo ================================
echo     DataSyncerX Project
echo   Data Operations Hub
echo ================================
echo.

echo Checking project structure...

REM Check if required directories exist
if not exist "frontend\src\pages" (
    echo ERROR: Frontend pages directory not found
    goto :error_exit
)

if not exist "backend\src\routes" (
    echo ERROR: Backend routes directory not found
    goto :error_exit
)

echo Project structure: OK
echo.

echo Available startup options:
echo.
echo 1. Start Full Application (Backend + Frontend)
echo 2. Start Backend Only
echo 3. Start Frontend Only
echo 4. Run Health Check
echo 5. View Project Information
echo 6. Exit
echo.

set /p choice="Enter your choice (1-6): "

if "%choice%"=="1" goto :start_full
if "%choice%"=="2" goto :start_backend
if "%choice%"=="3" goto :start_frontend
if "%choice%"=="4" goto :health_check
if "%choice%"=="5" goto :project_info
if "%choice%"=="6" goto :exit
goto :invalid_choice

:start_full
echo.
echo Starting DataSyncerX Full Application...
echo.
echo Starting Backend Server...
start "DataSyncerX Backend" cmd /k "cd backend && start-backend.bat"
timeout /t 3 /nobreak
echo Starting Frontend...
start "DataSyncerX Frontend" cmd /k "cd frontend && start-frontend.bat"
echo.
echo Both services started. Check the opened windows for status.
echo Backend: http://localhost:3001
echo Frontend: http://localhost:3000
goto :end

:start_backend
echo.
echo Starting Backend Only...
cd backend
call start-backend.bat
goto :end

:start_frontend
echo.
echo Starting Frontend Only...
cd frontend
call start-frontend.bat
goto :end

:health_check
echo.
echo Running Health Check...
echo.
echo Checking file structure...

if exist "frontend\src\pages\dashboard.html" (
    echo ✓ Dashboard page found
) else (
    echo ✗ Dashboard page missing
)

if exist "frontend\src\components\LoginPage.HTML" (
    echo ✓ Login page found
) else (
    echo ✗ Login page missing
)

if exist "backend\server.js" (
    echo ✓ Backend server found
) else (
    echo ✗ Backend server missing
)

if exist "frontend\src\scripts\dashboard-script.js" (
    echo ✓ Dashboard script found
) else (
    echo ✗ Dashboard script missing
)

echo.
echo Health check completed.
goto :end

:project_info
echo.
echo ================================
echo      Project Information
echo ================================
echo.
echo Name: DataSyncerX
echo Version: 1.0.0
echo Description: Data Operations Hub for ETL, ADF, and Power BI management
echo.
echo Structure:
echo - Frontend: HTML/CSS/JavaScript (Static files)
echo - Backend: Node.js/Express API
echo - Database: File-based (for development)
echo.
echo Features:
echo ✓ User Authentication
echo ✓ Dashboard with Job History
echo ✓ ETL Process Management
echo ✓ Azure Data Factory Integration
echo ✓ Power BI Dataset Management
echo ✓ Snowflake Job Triggering
echo ✓ Real-time Task Monitoring
echo.
echo URLs:
echo - Login: http://localhost:3001/
echo - Dashboard: http://localhost:3001/dashboard
echo - API Health: http://localhost:3001/api/health
echo.
goto :end

:invalid_choice
echo.
echo Invalid choice. Please select 1-6.
echo.
pause
cls
goto :start

:error_exit
echo.
echo Project startup failed due to missing files.
echo Please check the project structure and try again.
goto :end

:exit
echo.
echo Goodbye!
goto :end

:end
echo.
pause
