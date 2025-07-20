@echo off
echo DataSyncerX Backend Startup Script
echo ===================================

REM Set default profile to dev if not specified
if "%SPRING_PROFILE%"=="" set SPRING_PROFILE=dev

echo Selected Profile: %SPRING_PROFILE%
echo Building DataSyncerX Backend...
call mvn clean compile

if %ERRORLEVEL% EQU 0 (
    echo Build successful! Starting application with profile: %SPRING_PROFILE%
    call mvn spring-boot:run -Dspring-boot.run.profiles=%SPRING_PROFILE%
) else (
    echo Build failed!
    pause
)
