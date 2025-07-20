@echo off
echo Starting DataSyncerX Backend - Staging Environment
echo =================================================
set SPRING_PROFILE=stg
call start-backend.bat
