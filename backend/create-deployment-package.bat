@echo off
REM Production Deployment Script for DataSyncerX Backend
REM This script prepares and deploys the DataSyncerX Backend application

echo =========================================
echo DataSyncerX Backend Production Deployment
echo =========================================
echo.

REM Check if JAR file exists
if not exist "target\datasyncerx-backend-1.0.0.jar" (
    echo ERROR: JAR file not found. Please run 'mvn package' first.
    exit /b 1
)

REM Create deployment directory
if not exist "deployment" mkdir deployment

REM Copy JAR file
echo Copying application JAR...
copy "target\datasyncerx-backend-1.0.0.jar" "deployment\" >nul
if errorlevel 1 (
    echo ERROR: Failed to copy JAR file
    exit /b 1
)

REM Copy configuration files
echo Copying configuration files...
copy "src\main\resources\application*.properties" "deployment\" >nul 2>&1
copy "PRODUCTION_READY_GUIDE.md" "deployment\" >nul 2>&1

REM Create startup scripts
echo Creating startup scripts...

REM Production startup script
echo @echo off > deployment\start-production.bat
echo echo Starting DataSyncerX Backend in Production Mode... >> deployment\start-production.bat
echo java -jar datasyncerx-backend-1.0.0.jar --spring.profiles.active=prod --server.port=8080 >> deployment\start-production.bat

REM Development startup script
echo @echo off > deployment\start-development.bat
echo echo Starting DataSyncerX Backend in Development Mode... >> deployment\start-development.bat
echo java -jar datasyncerx-backend-1.0.0.jar --spring.profiles.active=dev --server.port=8080 >> deployment\start-development.bat

REM Create systemd service file for Linux deployment
echo [Unit] > deployment\datasyncerx-backend.service
echo Description=DataSyncerX Backend Application >> deployment\datasyncerx-backend.service
echo After=network.target >> deployment\datasyncerx-backend.service
echo. >> deployment\datasyncerx-backend.service
echo [Service] >> deployment\datasyncerx-backend.service
echo Type=simple >> deployment\datasyncerx-backend.service
echo User=datasyncerx >> deployment\datasyncerx-backend.service
echo WorkingDirectory=/opt/datasyncerx >> deployment\datasyncerx-backend.service
echo ExecStart=/usr/bin/java -jar datasyncerx-backend-1.0.0.jar --spring.profiles.active=prod >> deployment\datasyncerx-backend.service
echo Restart=always >> deployment\datasyncerx-backend.service
echo RestartSec=10 >> deployment\datasyncerx-backend.service
echo. >> deployment\datasyncerx-backend.service
echo [Install] >> deployment\datasyncerx-backend.service
echo WantedBy=multi-user.target >> deployment\datasyncerx-backend.service

REM Create environment-specific property files
echo Creating environment configuration...
echo # Production Environment Configuration > deployment\application-prod.properties
echo server.port=8080 >> deployment\application-prod.properties
echo logging.level.com.datasyncerx=INFO >> deployment\application-prod.properties
echo logging.level.org.springframework=WARN >> deployment\application-prod.properties
echo spring.jpa.show-sql=false >> deployment\application-prod.properties

echo # Development Environment Configuration > deployment\application-dev.properties
echo server.port=8080 >> deployment\application-dev.properties
echo logging.level.com.datasyncerx=DEBUG >> deployment\application-dev.properties
echo logging.level.org.springframework=INFO >> deployment\application-dev.properties
echo spring.jpa.show-sql=true >> deployment\application-dev.properties

REM Create health check script
echo @echo off > deployment\health-check.bat
echo echo Checking DataSyncerX Backend health... >> deployment\health-check.bat
echo curl -s http://localhost:8080/actuator/health ^>nul 2^>^&1 >> deployment\health-check.bat
echo if %%errorlevel%% equ 0 ( >> deployment\health-check.bat
echo     echo ✅ Application is healthy >> deployment\health-check.bat
echo ^) else ( >> deployment\health-check.bat
echo     echo ❌ Application is not responding >> deployment\health-check.bat
echo ^) >> deployment\health-check.bat

REM Create deployment README
echo # DataSyncerX Backend Deployment Package > deployment\README.md
echo. >> deployment\README.md
echo This package contains everything needed to deploy the DataSyncerX Backend application. >> deployment\README.md
echo. >> deployment\README.md
echo ## Files Included: >> deployment\README.md
echo - `datasyncerx-backend-1.0.0.jar` - Main application JAR >> deployment\README.md
echo - `start-production.bat` - Production startup script >> deployment\README.md
echo - `start-development.bat` - Development startup script >> deployment\README.md
echo - `health-check.bat` - Application health check script >> deployment\README.md
echo - `datasyncerx-backend.service` - Linux systemd service file >> deployment\README.md
echo - `application-*.properties` - Environment-specific configurations >> deployment\README.md
echo - `PRODUCTION_READY_GUIDE.md` - Complete deployment documentation >> deployment\README.md
echo. >> deployment\README.md
echo ## Quick Start: >> deployment\README.md
echo 1. Ensure Java 8+ is installed >> deployment\README.md
echo 2. Ensure Azure CLI is installed and user is logged in ^(`az login`^) >> deployment\README.md
echo 3. Run `start-production.bat` for production or `start-development.bat` for development >> deployment\README.md
echo 4. Application will be available at http://localhost:8080 >> deployment\README.md
echo. >> deployment\README.md
echo ## Verification: >> deployment\README.md
echo Run `health-check.bat` to verify the application is running correctly. >> deployment\README.md

echo.
echo ✅ Deployment package created successfully!
echo.
echo Deployment files are located in the 'deployment' directory:
dir deployment /b
echo.
echo To deploy:
echo 1. Copy the 'deployment' directory to your target server
echo 2. Ensure Java 8+ and Azure CLI are installed
echo 3. Run 'start-production.bat' or 'start-development.bat'
echo.
pause
