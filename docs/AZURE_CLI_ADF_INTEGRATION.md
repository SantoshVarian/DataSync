# Azure CLI ADF Integration Documentation

## Overview

This document describes the Azure CLI integration implemented for triggering Azure Data Factory (ADF) pipelines from the DataSyncerX UI. The integration uses Azure CLI with managed identity authentication instead of REST API calls to provide more reliable pipeline execution.

## Architecture Changes

### 1. New Azure CLI ADF Service (`AzureCLIADFService.java`)

**Purpose**: Executes ADF pipelines using Azure CLI commands with managed identity authentication.

**Key Features**:
- Managed identity authentication via `az login --identity`
- Subscription management with `az account set`
- Pipeline execution via `az datafactory pipeline create-run`
- Pipeline status monitoring via `az datafactory pipeline-run show`
- Automatic timeout and error handling
- JSON output parsing for run IDs and status

**Main Methods**:
- `executePipeline()` - Triggers ADF pipeline with parameters
- `getPipelineRunStatus()` - Gets pipeline run status
- `loginWithManagedIdentity()` - Authenticates with Azure
- `isAzureCLIAvailable()` - Checks if Azure CLI is installed

### 2. Updated ADF Pipeline Controller (`ADFPipelineController.java`)

**Changes Made**:
- Integrated `AzureCLIADFService` via dependency injection
- Modified `executePipeline()` method to use Azure CLI instead of REST API
- Enhanced `getPipelineStatus()` method to parse Azure CLI JSON output
- Added fallback to simulation mode when Azure CLI is unavailable
- Improved error handling and logging

### 3. Frontend Changes

**Simplified UI**:
- Removed "Advanced Options" section (timeout, retry count, priority, notifications)
- Cleaner, more focused interface
- Retained all essential ADF pipeline parameters
- Maintained existing form validation and user experience

## Azure CLI Commands Used

### 1. Authentication
```bash
az login --identity
```
- Uses managed identity for authentication
- No need for service principal credentials
- Inherits permissions from the hosting environment

### 2. Subscription Management
```bash
az account set --subscription {subscriptionId}
```
- Sets the active subscription for subsequent commands
- Ensures operations target the correct Azure subscription

### 3. Pipeline Execution
```bash
az datafactory pipeline create-run \
  --resource-group {resourceGroup} \
  --factory-name {dataFactoryName} \
  --pipeline-name {pipelineName} \
  --parameters '{parametersJson}'
```
- Triggers the specified ADF pipeline
- Passes pipeline parameters as JSON
- Returns run ID for tracking

### 4. Status Monitoring
```bash
az datafactory pipeline-run show \
  --resource-group {resourceGroup} \
  --factory-name {dataFactoryName} \
  --run-id {runId}
```
- Retrieves detailed pipeline run information
- Returns JSON with status, timestamps, and execution details

## Environment Configuration

### DEV Environment
- **Subscription**: `b94558aa-c765-4ee8-9cda-5c486cde1b6a`
- **Resource Group**: `dev01uapneu`
- **Data Factory**: `dev01mthqpl18uapadfneu`

### STG Environment
- **Subscription**: `6a83df9b-5eeb-42ad-b5d6-b661c6a9224d`
- **Resource Group**: `stg01uapneu`
- **Data Factory**: `stg01mthqpl18uapadfneu`

### QA Environment
- **Subscription**: `6a83df9b-5eeb-42ad-b5d6-b661c6a9224d`
- **Resource Group**: `qa01uapneu`
- **Data Factory**: `qa01mthqpl18uapadfneu`

## Pipeline Parameters

The following parameters are passed to ADF pipelines:

### Core Parameters
- `CustomerId` - Extracted from database name (VMS_{TENANTID}_DB)
- `SiteId` - Selected site code from UI
- `region` - Selected environment (DEV/STG/QA)
- `server` - Snowflake server URL
- `database` - Target database name

### Pipeline Configuration
- `IsAuraStaging` - Enable/disable Aura staging (0/1)
- `IsACDPStaging` - Enable/disable ACDP staging (0/1)
- `IsDW` - Enable/disable Data Warehouse (0/1)
- `AuraForceFullMigration` - Force full Aura migration (0/1)
- `ACDPForceFullMigration` - Force full ACDP migration (0/1)
- `DWForceFullMigration` - Force full DW migration (0/1)

### Execution Parameters
- `executionMode` - Set to "immediate"
- `timeout` - Default 60 minutes
- `retryCount` - Default 3 retries
- `priority` - Default "normal"

## Error Handling

### Azure CLI Availability Check
```java
public boolean isAzureCLIAvailable() {
    try {
        ProcessBuilder processBuilder = new ProcessBuilder("az", "--version");
        Process process = processBuilder.start();
        boolean finished = process.waitFor(10, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            return false;
        }
        return process.exitValue() == 0;
    } catch (Exception e) {
        logger.error("Error checking Azure CLI availability", e);
        return false;
    }
}
```

### Fallback Strategy
1. **Azure CLI Available**: Use Azure CLI commands for pipeline execution
2. **Azure CLI Unavailable**: Fall back to simulation mode for development
3. **Authentication Failure**: Log error and use simulation mode
4. **Pipeline Execution Failure**: Return detailed error message to UI

### Timeout Management
- **Login**: 60 seconds timeout
- **Subscription Set**: 30 seconds timeout
- **Pipeline Execution**: 120 seconds timeout
- **Status Check**: 30 seconds timeout

## Security Considerations

### Managed Identity Benefits
- No credential storage required
- Automatic token management
- Inherits Azure RBAC permissions
- Reduces security attack surface

### Required Azure Permissions
The managed identity needs the following permissions:
- **Data Factory Contributor** on target data factories
- **Reader** on subscription and resource groups
- **Pipeline execution** permissions

## Testing and Validation

### 1. Azure CLI Installation Check
```bash
az --version
```
Should return Azure CLI version information.

### 2. Managed Identity Authentication Test
```bash
az login --identity
az account show
```
Should authenticate successfully and show account details.

### 3. Pipeline Execution Test
Through the UI:
1. Select DEV environment
2. Choose VMS database (e.g., VMS_RQV6KA_DB)
3. Select site code
4. Configure pipeline parameters
5. Click "Trigger ADF Pipeline"

### 4. Status Monitoring Test
After pipeline execution:
1. Check pipeline status in UI
2. Verify run ID is returned
3. Monitor execution progress

## Troubleshooting

### Common Issues

#### 1. Azure CLI Not Found
**Error**: `Azure CLI is not available on this system`
**Solution**: Install Azure CLI or ensure it's in system PATH

#### 2. Authentication Failure
**Error**: `Failed to authenticate with managed identity`
**Solution**: 
- Verify managed identity is configured
- Check Azure RBAC permissions
- Ensure VM/App Service has managed identity enabled

#### 3. Pipeline Not Found
**Error**: `Pipeline execution failed: Pipeline not found`
**Solution**:
- Verify pipeline name construction
- Check if pipeline exists in target data factory
- Confirm resource group and data factory names

#### 4. Insufficient Permissions
**Error**: `Pipeline execution failed: Access denied`
**Solution**:
- Grant Data Factory Contributor role to managed identity
- Verify subscription and resource group access

### Debug Logging
Enable debug logging by setting log level to DEBUG:
```properties
logging.level.com.datasyncerx.service.AzureCLIADFService=DEBUG
```

## Benefits of Azure CLI Integration

### 1. Reliability
- More stable than REST API token management
- Built-in retry and error handling
- Standard Azure CLI error messages

### 2. Security
- Managed identity authentication
- No credential storage required
- Follows Azure security best practices

### 3. Maintainability
- Simpler authentication flow
- Standard Azure CLI commands
- Better error diagnostics

### 4. Scalability
- Handles multiple concurrent requests
- Timeout management for long-running operations
- Process isolation for each request

## Future Enhancements

### 1. Advanced Status Monitoring
- Real-time pipeline activity monitoring
- Detailed execution logs retrieval
- Activity-level status tracking

### 2. Bulk Pipeline Operations
- Multiple pipeline execution
- Batch status checking
- Parallel execution management

### 3. Enhanced Error Reporting
- Detailed Azure CLI error parsing
- User-friendly error messages
- Automated troubleshooting suggestions

### 4. Performance Optimization
- Connection pooling for Azure CLI processes
- Caching of authentication tokens
- Optimized JSON parsing

## Conclusion

The Azure CLI integration provides a robust, secure, and maintainable solution for ADF pipeline execution from the DataSyncerX UI. By leveraging managed identity authentication and standard Azure CLI commands, the solution reduces complexity while improving reliability and security.
