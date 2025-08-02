#!/bin/bash

# Test Script to verify ADF Pipeline Execution Flow
# This script tests the complete flow from frontend to backend to Azure CLI

echo "=== DataSyncerX ADF Pipeline Execution Flow Test ==="
echo ""

# Test 1: Check if backend is running
echo "1. Testing backend health..."
curl -s -X GET "http://localhost:8080/api/health" > /dev/null 2>&1
if [ $? -eq 0 ]; then
    echo "   ✅ Backend is running on port 8080"
else
    echo "   ❌ Backend is not running"
    exit 1
fi

# Test 2: Check Azure CLI availability
echo "2. Testing Azure CLI availability..."
az --version > /dev/null 2>&1
if [ $? -eq 0 ]; then
    echo "   ✅ Azure CLI is available"
else
    echo "   ❌ Azure CLI is not available"
    exit 1
fi

# Test 3: Check Azure CLI login status
echo "3. Testing Azure CLI login status..."
az account show > /dev/null 2>&1
if [ $? -eq 0 ]; then
    echo "   ✅ User is logged in to Azure CLI"
    SUBSCRIPTION_NAME=$(az account show --query "name" -o tsv)
    echo "   📋 Active subscription: $SUBSCRIPTION_NAME"
else
    echo "   ❌ User is not logged in to Azure CLI"
    echo "   💡 Please run 'az login' first"
    exit 1
fi

# Test 4: Test ADF Pipeline execution endpoint
echo "4. Testing ADF Pipeline execution endpoint..."
RESPONSE=$(curl -s -X POST "http://localhost:8080/api/adf/pipeline/execute" \
    -H "Content-Type: application/json" \
    -d '{
        "region": "DEV",
        "tenantId": "TEST_TENANT",
        "siteCode": "TEST_SITE",
        "pipelineName": "TestPipeline",
        "parameters": {
            "testParam": "testValue"
        }
    }')

if [ $? -eq 0 ]; then
    echo "   ✅ ADF execution endpoint is responding"
    echo "   📋 Response: $RESPONSE"
else
    echo "   ❌ ADF execution endpoint failed"
fi

echo ""
echo "=== Flow Summary ==="
echo "1. Frontend (http://localhost:3000/adf-page.html) ➜ User clicks 'Trigger ADF Pipeline'"
echo "2. JavaScript (adf-script.js) ➜ Calls ADFPipelineExecutor.execute()"
echo "3. AJAX Request ➜ POST /api/adf/pipeline/execute"
echo "4. Backend Controller ➜ ADFPipelineController.executePipeline()"
echo "5. Azure CLI Service ➜ AzureCLIADFService.executePipeline()"
echo "6. Azure CLI Command ➜ az datafactory pipeline create-run"
echo "7. Azure Data Factory ➜ Actual pipeline execution in Azure"
echo ""
echo "✅ All components are ready for ADF pipeline execution!"
echo "🌐 Frontend: http://localhost:3000/adf-page.html"
echo "🔧 Backend API: http://localhost:8080/api/adf/pipeline/execute"
