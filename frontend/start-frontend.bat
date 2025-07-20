@echo off
echo Starting DataSyncerX Frontend...
echo.

REM Check if Node.js is installed
node --version >nul 2>&1
if %errorlevel% neq 0 (
    echo WARNING: Node.js is not installed. Trying alternative methods...
    goto :try_alternatives
)

REM Check if npm is installed
npm --version >nul 2>&1
if %errorlevel% neq 0 (
    echo WARNING: npm is not installed. Trying alternative methods...
    goto :try_alternatives
)

REM Install dependencies if node_modules doesn't exist
if not exist "node_modules" (
    echo Installing dependencies...
    npm install
    if %errorlevel% neq 0 (
        echo ERROR: Failed to install dependencies
        goto :try_alternatives
    )
)

echo Starting frontend development server...
echo Open http://localhost:3000 to access the application
echo.

npm start
goto :end

:try_alternatives
echo.
echo Alternative 1: Using Python HTTP Server (if Python is installed)
python --version >nul 2>&1
if %errorlevel% equ 0 (
    echo Starting Python HTTP server on port 8000...
    echo Open http://localhost:8000/pages/dashboard.html
    cd src
    python -m http.server 8000
    goto :end
)

echo Alternative 2: Manual file opening
echo You can manually open the files in a web browser:
echo - Login: %cd%\src\components\LoginPage.HTML
echo - Dashboard: %cd%\src\pages\dashboard.html
echo.
echo For best experience, please install Node.js from https://nodejs.org/
echo.

:end
pause
