# Backend Auto-Start Script
# This script starts the DataSyncerX backend if it's not already running

Write-Host "🔍 Checking if backend is already running..." -ForegroundColor Cyan

# Check if backend is running by testing the health endpoint
try {
    $response = Invoke-RestMethod -Uri "http://localhost:8080/api/health" -Method GET -TimeoutSec 5
    if ($response.success) {
        Write-Host "✅ Backend is already running and healthy" -ForegroundColor Green
        exit 0
    }
} catch {
    Write-Host "⚠️ Backend not responding, starting it now..." -ForegroundColor Yellow
}

# Check if Java processes are running
$javaProcesses = Get-Process -Name "java" -ErrorAction SilentlyContinue
if ($javaProcesses) {
    Write-Host "⚡ Found existing Java processes, stopping them first..." -ForegroundColor Yellow
    $javaProcesses | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Seconds 2
}

Write-Host "🚀 Starting DataSyncerX backend..." -ForegroundColor Cyan

# Change to backend directory
$backendPath = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $backendPath

# Start the backend using the Maven task
try {
    # Set environment variables for Maven
    $env:MAVEN_OPTS = "-Dmaven.wagon.http.ssl.insecure=true -Dmaven.wagon.http.ssl.allowall=true -Dmaven.wagon.http.ssl.ignore.validity.dates=true -Dmaven.wagon.http.pool=false -Xms512m -Xmx2048m"
    
    # Start Maven in background
    $process = Start-Process -FilePath "cmd" -ArgumentList "/c", "mvn-ssl-fix.bat spring-boot:run -Dspring.profiles.active=dev" -PassThru -WindowStyle Hidden
    
    Write-Host "⏳ Waiting for backend to start up..." -ForegroundColor Yellow
    
    # Wait up to 60 seconds for backend to be ready
    $maxAttempts = 30
    $attempt = 0
    
    while ($attempt -lt $maxAttempts) {
        Start-Sleep -Seconds 2
        $attempt++
        
        try {
            $healthCheck = Invoke-RestMethod -Uri "http://localhost:8080/api/health" -Method GET -TimeoutSec 5
            if ($healthCheck.success) {
                Write-Host "✅ Backend started successfully!" -ForegroundColor Green
                Write-Host "🌐 Backend is running on http://localhost:8080" -ForegroundColor Green
                exit 0
            }
        } catch {
            Write-Host "⏳ Attempt $attempt/$maxAttempts - waiting for backend..." -ForegroundColor Gray
        }
    }
    
    Write-Host "❌ Backend startup timeout after 60 seconds" -ForegroundColor Red
    exit 1
    
} catch {
    Write-Host "❌ Failed to start backend: $_" -ForegroundColor Red
    exit 1
}
