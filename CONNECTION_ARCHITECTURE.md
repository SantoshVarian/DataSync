# DataSyncerX Connection Architecture

## Overview
The connection management has been restructured to move all connection logic to the backend and use query-based operations instead of direct connections in the frontend.

## Backend Components

### 1. Connection Manager (`backend/src/config/connectionManager.js`)
- Handles all Snowflake connections on the server side
- Manages connection pooling and lifecycle
- Provides connection testing and validation
- Maps regions to server URLs automatically

### 2. Query Manager (`backend/src/config/queryManager.js`)
- Contains all pre-defined queries for ADF, ETL, and PowerBI operations
- Organized by categories: `adf`, `etl`, `powerbi`, `common`
- Provides secure query execution with parameterized queries
- Eliminates need for dynamic SQL generation in frontend

### 3. Connection Routes (`backend/src/routes/connectionRoutes.js`)
- RESTful API endpoints for connection and query operations
- Handles connection testing, job triggering, and query execution
- Provides unified interface for all frontend components

## Frontend Components

### 1. Connection Helper (`frontend/src/scripts/connection-helper.js`)
- Lightweight frontend helper for UI interactions
- Communicates with backend via REST API
- Maintains only UI state (no actual connections)
- Provides cross-tab synchronization for UI elements

## API Endpoints

### Connection Management
- `POST /api/connection/test` - Test Snowflake connection
- `POST /api/connection/disconnect` - Close connection
- `GET /api/connection/active` - List active connections

### Database Management
- `GET /api/databases/:region` - Get databases list for specific region (DEV/STG/QA)
- `GET /api/databases/:region/cached` - Get cached databases for specific region
- `DELETE /api/databases/cache/:region?` - Clear databases cache (specific region or all)

### Query Execution
- `POST /api/query/execute` - Execute predefined queries
- `GET /api/query/categories` - Get available query categories
- `GET /api/query/category/:category` - Get queries for category

### Job Management
- `POST /api/job/trigger` - Trigger ADF/ETL/PowerBI jobs
- `GET /api/job/status/:jobId` - Get job execution status

## Query Categories

### ADF Queries
- `getPipelineStatus` - Get current pipeline status
- `getPipelineHistory` - Get pipeline execution history
- `triggerPipeline` - Log pipeline trigger event
- `updatePipelineStatus` - Update pipeline execution status
- `getFailedPipelines` - Get failed pipeline details

### ETL Queries
- `getJobStatus` - Get ETL job status
- `getTaskDetails` - Get task-level details
- `startEtlJob` - Start new ETL job
- `updateJobProgress` - Update job progress
- `insertTaskRun` - Log task execution
- `updateTaskProgress` - Update task progress
- `getPerformanceMetrics` - Get ETL performance statistics

### PowerBI Queries
- `getDatasetStatus` - Get dataset refresh status
- `getWorkspaceInfo` - Get workspace information
- `triggerDatasetRefresh` - Trigger dataset refresh
- `updateRefreshStatus` - Update refresh status
- `getRefreshHistory` - Get refresh history
- `getUsageStats` - Get PowerBI usage statistics

### Common Queries
- `getDatabasesList` - Get all databases from selected region using system credentials
- `getDatabasesWithDetails` - Get databases with metadata (owner, creation date, etc.)
- `getDatabasesCount` - Get total count of databases
- `getAccountInfo` - Get current account and region information
- `getSystemHealth` - Get overall system health across all components
- `getRecentActivity` - Get recent activity across ADF/ETL/PowerBI
- `getErrorSummary` - Get error summary across all systems

## Security Benefits

1. **No credentials in frontend** - All connection credentials stay on the server
2. **Predefined queries only** - No dynamic SQL injection risks
3. **Centralized access control** - All database access goes through backend API
4. **Connection pooling** - Efficient resource management on server
5. **System credentials isolation** - Database queries use dedicated system account

## System Credentials for Database Queries

The system uses dedicated credentials for fetching database lists from each region:

- **Username**: `Datasync`
- **Password**: `Datasyncerx@1234`
- **Warehouse**: `FLYWAY_WH`
- **Role**: `ACDP_FLYWAY_ROLE`

These credentials are used automatically when fetching databases via:
- `GET /api/databases/:region` endpoint
- `getDatabasesList` query in the common category

The system caches database lists for 5 minutes to improve performance and reduce server load.

## Usage Examples

### Frontend - Test Connection
```javascript
const config = {
    region: 'DEV',
    userName: 'user@company.com',
    warehouse: 'ETL_WH',
    database: 'DATA_WAREHOUSE',
    schema: 'CNFG'
};

const result = await window.connectionHelper.testConnection(config);
```

### Frontend - Execute Query
```javascript
// Get ADF pipeline status
const result = await window.connectionHelper.executeQuery('adf', 'getPipelineStatus');

// Get ETL job status with parameters
const result = await window.connectionHelper.executeQuery('etl', 'getTaskDetails', ['job_123']);

// Get databases list for specific region
const result = await window.connectionHelper.getDatabasesList('DEV');

// Get cached databases
const cached = await window.connectionHelper.getCachedDatabases('DEV');
```

### Frontend - Trigger Job
```javascript
const result = await window.connectionHelper.triggerJob('ETL', {
    jobName: 'DV_ETL_DAILY',
    triggeredBy: 'john.doe@company.com'
});
```

## Migration Guide

### Old Frontend Code (REMOVED):
```javascript
// OLD - Direct connection management in frontend
window.globalConnectionManager.testConnection(config);
window.globalConnectionManager.triggerJob('DV-ETL', params);
```

### New Frontend Code:
```javascript
// NEW - API-based operations
window.connectionHelper.testConnection(config);
window.connectionHelper.triggerJob('ETL', params);
window.connectionHelper.executeQuery('etl', 'getJobStatus');

// NEW - Database management
window.connectionHelper.getDatabasesList('DEV');
window.connectionHelper.getCachedDatabases('STG');
window.connectionHelper.clearDatabasesCache('QA');
```

## Configuration

### Backend Dependencies
Add to `backend/package.json`:
```json
{
  "dependencies": {
    "snowflake-sdk": "^1.9.3"
  }
}
```

### Environment Variables
Set in `.env` file:
```
SNOWFLAKE_DEV_ACCOUNT=variananalytics_eng.switzerland-north.azure
SNOWFLAKE_STG_ACCOUNT=ua62362.east-us-2.azure
SNOWFLAKE_QA_ACCOUNT=ou51751.east-us-2.azure
```

## Installation

1. Install backend dependencies:
```bash
cd backend
npm install
```

2. Update frontend script references to use `connection-helper.js` instead of `global-connection-manager.js`

3. Start the backend server:
```bash
npm start
```

The system now provides a secure, scalable connection architecture with all database operations centralized in the backend.
