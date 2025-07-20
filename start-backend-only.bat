@echo off
echo ========================================
echo DataSyncerX Backend Auto-Starter
echo ========================================

cd "%~dp0backend"

echo Checking if backend is already running...
curl -s http://localhost:8080/api/health > nul 2>&1
if %errorlevel% == 0 (
    echo ✅ Backend is already running
    echo Backend is available at: http://localhost:8080
    pause
    exit /b 0
)

echo ⚠️ Backend not running, starting now...

echo Stopping any existing Java processes...
taskkill /F /IM java.exe > nul 2>&1

echo.
echo 🚀 Starting DataSyncerX Backend...
echo This will open a new window with the backend server.
echo Do not close that window while using DataSyncerX.
echo.

start "DataSyncerX Backend" cmd /k "mvn-ssl-fix.bat spring-boot:run -Dspring.profiles.active=dev"

echo.
echo ⏳ Waiting for backend to start...
:check_backend
timeout /t 5 /nobreak > nul
curl -s http://localhost:8080/api/health > nul 2>&1
if %errorlevel% neq 0 (
    echo Still starting...
    goto check_backend
)

echo.
echo ✅ Backend started successfully!
echo Backend is available at: http://localhost:8080
echo.
pause
