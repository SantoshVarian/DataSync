@echo off
echo ========================================
echo DataSyncerX Auto-Start Setup
echo ========================================

echo Installing launcher dependencies...
cd "%~dp0"
if exist "node_modules" (
    echo Dependencies already installed.
) else (
    npm install express cors --save
)

echo.
echo Starting launcher service...
start "DataSyncerX Launcher" cmd /k "node backend-launcher.js"

echo.
echo Waiting for launcher to initialize...
timeout /t 3 /nobreak > nul

echo.
echo Opening frontend in browser...
timeout /t 2 /nobreak > nul

echo.
echo ========================================
echo Setup Complete!
echo ========================================
echo.
echo Services:
echo - Frontend: http://127.0.0.1:5500
echo - Backend: http://localhost:8080 (auto-started)
echo - Launcher: http://localhost:3001
echo.
echo The backend will start automatically when you access the frontend.
echo.
pause
