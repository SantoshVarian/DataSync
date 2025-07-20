@echo off
echo Starting DataSyncerX Backend - Production Environment
echo ====================================================
set SPRING_PROFILE=prod
call start-backend.bat
