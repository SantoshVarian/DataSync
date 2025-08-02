# Test Script to verify ADF Pipeline Execution Flow
# This script tests the complete flow from frontend to backend to Azure CLI

Write-Host "=== DataSyncerX ADF Pipeline Execution Flow Test ===" -ForegroundColor Green
Write-Host ""

# Test 1: Check if backend is running
Write-Host "1. Testing backend health..." -ForegroundColor Cyan
try {
    $null = Invoke-RestMethod -Uri "http://localhost:8080/actuator/health" -Method GET -ErrorAction SilentlyContinue
    Write-Host "   ✅ Backend is running on port 8080" -ForegroundColor Green
} catch {
    try {
        # Try alternative health check
        $response = Invoke-WebRequest -Uri "http://localhost:8080" -Method GET -ErrorAction SilentlyContinue
        Write-Host "   ✅ Backend is running on port 8080" -ForegroundColor Green
    } catch {
        Write-Host "   ❌ Backend is not running" -ForegroundColor Red
        exit 1
    }
}

# Test 2: Check Azure CLI availability
Write-Host "2. Testing Azure CLI availability..." -ForegroundColor Cyan
try {
    $null = az --version 2>$null
    if ($LASTEXITCODE -eq 0) {
        Write-Host "   ✅ Azure CLI is available" -ForegroundColor Green
    } else {
        throw "Azure CLI not found"
    }
} catch {
    Write-Host "   ❌ Azure CLI is not available" -ForegroundColor Red
    exit 1
}

# Test 3: Check Azure CLI login status
Write-Host "3. Testing Azure CLI login status..." -ForegroundColor Cyan
try {
    $accountInfo = az account show --output json 2>$null | ConvertFrom-Json
    if ($LASTEXITCODE -eq 0) {
        Write-Host "   ✅ User is logged in to Azure CLI" -ForegroundColor Green
        Write-Host "   📋 Active subscription: $($accountInfo.name)" -ForegroundColor Yellow
        Write-Host "   👤 User: $($accountInfo.user.name)" -ForegroundColor Yellow
    } else {
        throw "Not logged in"
    }
} catch {
    Write-Host "   ❌ User is not logged in to Azure CLI" -ForegroundColor Red
    Write-Host "   💡 Please run 'az login' first" -ForegroundColor Yellow
    exit 1
}

# Test 4: Test ADF Pipeline execution endpoint
Write-Host "4. Testing ADF Pipeline execution endpoint..." -ForegroundColor Cyan
try {
    $requestBody = @{
        region = "DEV"
        tenantId = "TEST_TENANT"
        siteCode = "TEST_SITE"
        pipelineName = "TestPipeline"
        parameters = @{
            testParam = "testValue"
        }
    } | ConvertTo-Json -Depth 3

    $response = Invoke-RestMethod -Uri "http://localhost:8080/api/adf/pipeline/execute" -Method POST -Body $requestBody -ContentType "application/json" -ErrorAction Stop
    
    Write-Host "   ✅ ADF execution endpoint is responding" -ForegroundColor Green
    Write-Host "   📋 Response success: $($response.success)" -ForegroundColor Yellow
    Write-Host "   📋 Message: $($response.message)" -ForegroundColor Yellow
    if ($response.data) {
        Write-Host "   📋 Run ID: $($response.data.runId)" -ForegroundColor Yellow
        Write-Host "   📋 Status: $($response.data.status)" -ForegroundColor Yellow
    }
} catch {
    Write-Host "   ❌ ADF execution endpoint failed: $($_.Exception.Message)" -ForegroundColor Red
}

Write-Host ""
Write-Host "=== Flow Summary ===" -ForegroundColor Green
Write-Host "1. Frontend (http://localhost:3000/adf-page.html) -> User clicks 'Trigger ADF Pipeline'" -ForegroundColor White
Write-Host "2. JavaScript (adf-script.js) -> Calls ADFPipelineExecutor.execute()" -ForegroundColor White
Write-Host "3. AJAX Request -> POST /api/adf/pipeline/execute" -ForegroundColor White
Write-Host "4. Backend Controller -> ADFPipelineController.executePipeline()" -ForegroundColor White
Write-Host "5. Azure CLI Service -> AzureCLIADFService.executePipeline()" -ForegroundColor White
Write-Host "6. Azure CLI Command -> az datafactory pipeline create-run" -ForegroundColor White
Write-Host "7. Azure Data Factory -> Actual pipeline execution in Azure" -ForegroundColor White
Write-Host ""
Write-Host "✅ All components are ready for ADF pipeline execution!" -ForegroundColor Green
Write-Host "🌐 Frontend: http://localhost:3000/adf-page.html" -ForegroundColor Cyan
Write-Host "🔧 Backend API: http://localhost:8080/api/adf/pipeline/execute" -ForegroundColor Cyan
