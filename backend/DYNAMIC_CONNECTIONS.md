# Dynamic Multi-Environment Connection System

## Overview
The ConnectionService has been updated to support dynamic connections across multiple environments (dev, qa, stg). You can now use the same service methods to connect to any configured environment.

## Updated API Endpoints

### Connection Testing

#### Test Connection (POST)
```http
POST /api/connection/test
Content-Type: application/json

{
  "environment": "dev"
}
```

#### Test Connection (GET)
```http
GET /api/connection/test/{environment}
```

**Examples:**
```bash
# Test development environment
curl http://localhost:8080/api/connection/test/dev

# Test QA environment  
curl http://localhost:8080/api/connection/test/qa

# Test staging environment
curl http://localhost:8080/api/connection/test/stg
```

### Active Connections

#### Get Active Connections by Environment
```http
GET /api/connection/active/{environment}
```

**Examples:**
```bash
# Get active connections for dev
curl http://localhost:8080/api/connection/active/dev

# Get active connections for qa
curl http://localhost:8080/api/connection/active/qa

# Get active connections for staging
curl http://localhost:8080/api/connection/active/stg
```

### Connection Diagnostics

#### Diagnose Connection Issues
```http
GET /api/connection/diagnose/{environment}
```

**Examples:**
```bash
# Diagnose dev environment
curl http://localhost:8080/api/connection/diagnose/dev

# Diagnose qa environment
curl http://localhost:8080/api/connection/diagnose/qa

# Diagnose staging environment
curl http://localhost:8080/api/connection/diagnose/stg
```

## Environment Configurations

### Development (dev)
- **URL**: `SHS-VARIANANALYTICS_ENGINE-DEV.snowflakecomputing.com`
- **Username**: `Datasync`
- **Password**: `Datasyncerx@1234`
- **Role**: `ACDP_FLYWAY_ROLE`
- **Schema**: `CNFG`

### QA (qa)
- **URL**: `SHS-VARIANANALYTICS_ENGINE-QA.snowflakecomputing.com`
- **Username**: `Datasyncqa`
- **Password**: `Datasyncerx@1234qa`
- **Role**: `ACDP_FLYWAY_ROLE`
- **Schema**: `CNFG`

### Staging (stg)
- **URL**: `SHS-VARIANANALYTICS_ENGINE-STG.snowflakecomputing.com`
- **Username**: `Datasyncstg`
- **Password**: `Datasyncerx@1234stg`
- **Role**: `ACDP_FLYWAY_ROLE`
- **Schema**: `CNFG`

## How It Works

### Dynamic DataSource Resolution
The system dynamically resolves DataSource beans based on the environment:
- `dev` → `devDataSource`
- `qa` → `qaDataSource` 
- `stg` → `stgDataSource`

### Profile-Based Activation
Only the DataSource for the active Spring profile will be available:
- When running with `-Dspring.profiles.active=dev`, only `devDataSource` is available
- When running with `-Dspring.profiles.active=qa`, only `qaDataSource` is available
- When running with `-Dspring.profiles.active=stg`, only `stgDataSource` is available

### Connection Registry
All environments are registered in the ConnectionRegistry regardless of active profile, allowing:
- Cross-environment connection information lookup
- Environment validation
- Connection metadata management

## Sample API Responses

### Connection Test Success
```json
{
  "success": true,
  "message": "Connection successful - Snowflake version: 8.4.0",
  "data": {
    "success": true,
    "environment": "dev",
    "duration": 1234,
    "message": "Connection successful - Snowflake version: 8.4.0"
  }
}
```

### Connection Test Failure (DataSource Not Available)
```json
{
  "success": false,
  "message": "DataSource not available for environment 'qa' (profile may not be active)",
  "data": {
    "success": false,
    "environment": "qa",
    "duration": 5,
    "message": "DataSource not available for environment 'qa' (profile may not be active)"
  }
}
```

### Connection Diagnostics
```json
{
  "success": true,
  "message": "Connection diagnostics completed successfully for dev",
  "data": {
    "environment": "dev",
    "timestamp": "2025-07-15T10:30:00",
    "environmentRegistered": true,
    "connectionInfo": {
      "name": "Development Snowflake",
      "url": "jdbc:snowflake://SHS-VARIANANALYTICS_ENGINE-DEV.snowflakecomputing.com",
      "username": "Datasync",
      "role": "ACDP_FLYWAY_ROLE",
      "schema": "CNFG",
      "maxPoolSize": 5,
      "minIdle": 2
    },
    "dataSourceAvailable": true,
    "connectionSuccessful": true,
    "connectionTimeMs": 567,
    "queryTest": true,
    "snowflakeVersion": "8.4.0",
    "currentRole": "ACDP_FLYWAY_ROLE",
    "currentSchema": "CNFG",
    "currentWarehouse": "COMPUTE_WH",
    "overallStatus": true
  }
}
```

## Usage Examples

### Test All Environments
```bash
# Test each environment
curl http://localhost:8080/api/connection/test/dev
curl http://localhost:8080/api/connection/test/qa  
curl http://localhost:8080/api/connection/test/stg

# Only the active profile's environment will succeed
# Others will return "DataSource not available" message
```

### Environment Switching
```bash
# Run with different profiles to test different environments
mvn spring-boot:run -Dspring.profiles.active=dev    # Test dev
mvn spring-boot:run -Dspring.profiles.active=qa     # Test qa
mvn spring-boot:run -Dspring.profiles.active=stg    # Test stg
```

### Full Diagnostics
```bash
# Get comprehensive diagnostics for active environment
curl http://localhost:8080/api/connection/diagnose/dev

# This will show:
# - Environment registration status
# - Connection configuration details
# - DataSource availability
# - Actual connection test results
# - Snowflake version and context info
```

## Benefits

1. **Unified API**: Same endpoints work for all environments
2. **Environment Isolation**: Each environment has separate connection pools
3. **Dynamic Resolution**: Automatically resolves correct DataSource
4. **Comprehensive Diagnostics**: Detailed connection health information
5. **Graceful Degradation**: Clear error messages when environment unavailable
6. **Backward Compatibility**: Still supports region-based calls

## Error Handling

The system provides clear error messages for various scenarios:
- **Environment not registered**: "Environment 'xyz' not found in connection registry"
- **DataSource unavailable**: "DataSource not available for environment 'xyz' (profile may not be active)"
- **Connection failure**: Detailed SQL error messages with error codes
- **Query failures**: Specific query execution errors

This dynamic system allows you to use the same codebase and API endpoints across all environments while maintaining proper isolation and configuration management!
