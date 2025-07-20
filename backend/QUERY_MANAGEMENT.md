# Query Management System

## Overview
The Query Management System provides a centralized repository for storing and executing SQL queries across different environments. It includes predefined queries for common operations and supports dynamic query execution.

## Architecture

### Components
1. **QueryRepository** - Central storage for all SQL queries
2. **QueryExecutionService** - Service for executing queries across environments  
3. **QueryController** - REST API endpoints for query operations
4. **QueryExecutionResult** - Result object with execution details

## Available Queries

### Database Queries
- **show_databases** - `SHOW DATABASES`
- **database_list** - List databases with details
- **schema_list** - List schemas with details  
- **table_list** - List tables with details

### Connection & System Queries
- **current_version** - `SELECT CURRENT_VERSION()`
- **current_role** - `SELECT CURRENT_ROLE()`
- **current_schema** - `SELECT CURRENT_SCHEMA()`
- **current_warehouse** - `SELECT CURRENT_WAREHOUSE()`
- **current_user** - `SELECT CURRENT_USER()`
- **current_session** - `SELECT CURRENT_SESSION()`

### Monitoring Queries
- **active_sessions** - Count active sessions
- **session_details** - Get active session details
- **query_history** - Get recent query history (24 hours)
- **storage_usage** - Get storage usage statistics (30 days)
- **warehouse_usage** - Get warehouse usage statistics (7 days)

### Security Queries
- **current_grants** - Get current user grants
- **role_grants** - Get current role grants
- **user_roles** - Get user role assignments

### Data Queries
- **table_row_counts** - Get table row counts
- **system_health** - Get system health status

## API Endpoints

### Execute Query by Key
```http
GET /api/query/execute/{queryKey}/{environment}
```

**Examples:**
```bash
# Show databases in dev environment
curl http://localhost:8080/api/query/execute/show_databases/dev

# Get current version in qa environment
curl http://localhost:8080/api/query/execute/current_version/qa

# List tables in staging environment
curl http://localhost:8080/api/query/execute/table_list/stg
```

### Show Databases (Specialized Endpoint)
```http
GET /api/query/databases/{environment}
```

**Examples:**
```bash
# Get databases in dev
curl http://localhost:8080/api/query/databases/dev

# Get databases in qa
curl http://localhost:8080/api/query/databases/qa

# Get databases in staging
curl http://localhost:8080/api/query/databases/stg
```

### Get Available Queries
```http
GET /api/query/available
```

**Example:**
```bash
curl http://localhost:8080/api/query/available
```

### Quick Access Endpoints

#### Get Snowflake Version
```http
GET /api/query/version/{environment}
```

#### Get Current Role
```http
GET /api/query/role/{environment}
```

#### Get Current Schema
```http
GET /api/query/schema/{environment}
```

**Examples:**
```bash
# Get version from dev
curl http://localhost:8080/api/query/version/dev

# Get role from qa  
curl http://localhost:8080/api/query/role/qa

# Get schema from staging
curl http://localhost:8080/api/query/schema/stg
```

## Response Format

### Query Execution Result
```json
{
  "success": true,
  "message": "Query 'show_databases' executed successfully on dev",
  "data": {
    "queryKey": "show_databases",
    "queryText": "SHOW DATABASES",
    "environment": "dev",
    "success": true,
    "errorMessage": null,
    "columnNames": ["name"],
    "rows": [
      ["DATABASE1"],
      ["DATABASE2"],
      ["DATABASE3"]
    ],
    "rowCount": 3,
    "executionTimeMs": 245
  }
}
```

### Database List Response
```json
{
  "success": true,
  "message": "Retrieved 3 database(s) from dev",
  "data": [
    "DATABASE1",
    "DATABASE2", 
    "DATABASE3"
  ]
}
```

### Available Queries Response
```json
{
  "success": true,
  "message": "Retrieved 20 available queries",
  "data": {
    "show_databases": "Show all databases",
    "current_version": "Get Snowflake version",
    "current_role": "Get current role",
    "table_list": "List tables with details",
    "active_sessions": "Count active sessions"
  }
}
```

### Error Response
```json
{
  "success": false,
  "message": "Query 'invalid_query' failed on dev: Query not found: invalid_query",
  "data": {
    "queryKey": "invalid_query",
    "environment": "dev",
    "success": false,
    "errorMessage": "Query not found: invalid_query",
    "executionTimeMs": 2
  }
}
```

## Usage Examples

### Basic Query Execution
```bash
# Execute show_databases query on dev environment
curl http://localhost:8080/api/query/execute/show_databases/dev

# Get current Snowflake version from qa
curl http://localhost:8080/api/query/execute/current_version/qa

# List all tables in staging
curl http://localhost:8080/api/query/execute/table_list/stg
```

### Environment-Specific Operations
```bash
# Show databases in all environments
curl http://localhost:8080/api/query/databases/dev
curl http://localhost:8080/api/query/databases/qa
curl http://localhost:8080/api/query/databases/stg

# Compare versions across environments
curl http://localhost:8080/api/query/version/dev
curl http://localhost:8080/api/query/version/qa
curl http://localhost:8080/api/query/version/stg
```

### Monitoring Operations
```bash
# Check active sessions
curl http://localhost:8080/api/query/execute/active_sessions/dev

# Get query history
curl http://localhost:8080/api/query/execute/query_history/dev

# Check storage usage
curl http://localhost:8080/api/query/execute/storage_usage/dev
```

## Features

### Centralized Query Management
- All queries stored in one location
- Easy to add, modify, or remove queries
- Consistent query formatting and documentation

### Multi-Environment Support
- Execute same query across different environments
- Environment-specific error handling
- Connection validation per environment

### Rich Query Results
- Full result sets with column names and data
- Execution timing information
- Detailed error reporting with SQL states and error codes

### Specialized Endpoints
- Quick access to common operations
- Simplified responses for specific use cases
- Optimized for frontend consumption

### Performance Monitoring
- Execution time tracking
- Row count reporting
- Connection diagnostics

## Adding Custom Queries

You can add custom queries to the QueryRepository:

```java
@Autowired
private QueryRepository queryRepository;

// Add a custom query
queryRepository.addQuery("custom_query", "SELECT * FROM CUSTOM_TABLE WHERE ID = ${id}");

// Execute with parameters
Map<String, String> params = Map.of("id", "123");
QueryExecutionResult result = queryExecutionService.executeQuery("custom_query", "dev", params);
```

## Error Handling

The system provides comprehensive error handling:

1. **Environment Validation**: Checks if environment exists
2. **DataSource Availability**: Verifies connection is available  
3. **Query Validation**: Ensures query exists in repository
4. **SQL Errors**: Captures and reports database errors
5. **Execution Timeouts**: Handles connection timeouts gracefully

## Best Practices

1. **Use Predefined Queries**: Leverage existing queries when possible
2. **Environment Testing**: Test queries in dev before using in qa/stg
3. **Parameter Validation**: Always validate parameters before execution
4. **Error Monitoring**: Monitor query execution results and errors
5. **Performance Tracking**: Use execution time data for optimization

This Query Management System provides a robust, scalable foundation for executing SQL operations across your multi-environment Snowflake infrastructure!
