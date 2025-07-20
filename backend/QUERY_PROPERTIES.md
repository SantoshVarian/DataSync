# Properties-Based Query Management

## Overview
The Query Management System now uses a properties file (`queries.properties`) to store all SQL queries in a key-value format. This approach provides better maintainability and allows query modifications without code compilation.

## Query Properties File Location
```
src/main/resources/queries.properties
```

## Properties File Format
All queries are stored in the format:
```properties
query.{key_name}={SQL_STATEMENT}
```

## Available Queries

### Database Queries
```properties
query.show_databases=SHOW DATABASES
query.database_list=SELECT DATABASE_NAME, DATABASE_OWNER, COMMENT, CREATED, LAST_ALTERED FROM INFORMATION_SCHEMA.DATABASES ORDER BY DATABASE_NAME
query.schema_list=SELECT SCHEMA_NAME, SCHEMA_OWNER, COMMENT, CREATED, LAST_ALTERED FROM INFORMATION_SCHEMA.SCHEMATA ORDER BY SCHEMA_NAME
query.table_list=SELECT TABLE_NAME, TABLE_TYPE, ROW_COUNT, BYTES, COMMENT, CREATED, LAST_ALTERED FROM INFORMATION_SCHEMA.TABLES ORDER BY TABLE_NAME
query.database_sizes=SELECT DATABASE_NAME, SUM(BYTES) as TOTAL_BYTES FROM INFORMATION_SCHEMA.TABLES GROUP BY DATABASE_NAME ORDER BY TOTAL_BYTES DESC
query.schema_sizes=SELECT TABLE_SCHEMA, SUM(BYTES) as TOTAL_BYTES FROM INFORMATION_SCHEMA.TABLES GROUP BY TABLE_SCHEMA ORDER BY TOTAL_BYTES DESC
query.largest_tables=SELECT TABLE_NAME, TABLE_SCHEMA, ROW_COUNT, BYTES FROM INFORMATION_SCHEMA.TABLES WHERE ROW_COUNT > 0 ORDER BY BYTES DESC LIMIT 10
```

### System Information Queries
```properties
query.current_version=SELECT CURRENT_VERSION()
query.current_role=SELECT CURRENT_ROLE()
query.current_schema=SELECT CURRENT_SCHEMA()
query.current_warehouse=SELECT CURRENT_WAREHOUSE()
query.current_user=SELECT CURRENT_USER()
query.current_session=SELECT CURRENT_SESSION()
query.environment_info=SELECT 'Environment' as INFO_TYPE, CURRENT_ACCOUNT() as ACCOUNT, CURRENT_REGION() as REGION, CURRENT_VERSION() as VERSION
```

### Monitoring Queries
```properties
query.active_sessions=SELECT COUNT(*) FROM INFORMATION_SCHEMA.SESSIONS WHERE IS_ACTIVE = TRUE
query.session_details=SELECT SESSION_ID, USER_NAME, ROLE_NAME, DATABASE_NAME, SCHEMA_NAME, WAREHOUSE_NAME, LOGIN_TIME, CLIENT_APPLICATION_ID FROM INFORMATION_SCHEMA.SESSIONS WHERE IS_ACTIVE = TRUE
query.query_history=SELECT QUERY_ID, QUERY_TEXT, USER_NAME, ROLE_NAME, WAREHOUSE_NAME, DATABASE_NAME, SCHEMA_NAME, START_TIME, END_TIME, TOTAL_ELAPSED_TIME, EXECUTION_STATUS, ERROR_CODE, ERROR_MESSAGE FROM SNOWFLAKE.ACCOUNT_USAGE.QUERY_HISTORY WHERE START_TIME >= DATEADD(hour, -24, CURRENT_TIMESTAMP()) ORDER BY START_TIME DESC LIMIT 100
```

### Warehouse Queries
```properties
query.warehouse_list=SHOW WAREHOUSES
query.warehouse_usage=SELECT WAREHOUSE_NAME, CREDITS_USED, CREDITS_USED_COMPUTE, CREDITS_USED_CLOUD_SERVICES FROM SNOWFLAKE.ACCOUNT_USAGE.WAREHOUSE_METERING_HISTORY WHERE START_TIME >= DATEADD(day, -7, CURRENT_TIMESTAMP()) ORDER BY START_TIME DESC
```

### Security Queries
```properties
query.current_grants=SHOW GRANTS TO USER CURRENT_USER()
query.role_grants=SHOW GRANTS TO ROLE CURRENT_ROLE()
query.user_roles=SHOW GRANTS TO USER CURRENT_USER()
```

### Diagnostic Queries
```properties
query.connection_test=SELECT 'Connection Test' as TEST, CURRENT_TIMESTAMP() as TIMESTAMP, CURRENT_USER() as USER, CURRENT_ROLE() as ROLE, CURRENT_SCHEMA() as SCHEMA
query.permissions_check=SELECT 'Permissions' as TEST, CURRENT_ROLE() as CURRENT_ROLE, CURRENT_WAREHOUSE() as CURRENT_WAREHOUSE, CURRENT_DATABASE() as CURRENT_DATABASE
```

## API Usage Examples

### Execute show_databases Query
```bash
# Show databases in dev environment
curl http://localhost:8080/api/query/execute/show_databases/dev

# Show databases in qa environment
curl http://localhost:8080/api/query/execute/show_databases/qa

# Show databases in staging environment
curl http://localhost:8080/api/query/execute/show_databases/stg
```

### Execute Other Queries
```bash
# Get current version
curl http://localhost:8080/api/query/execute/current_version/dev

# Get database list with details
curl http://localhost:8080/api/query/execute/database_list/dev

# Get largest tables
curl http://localhost:8080/api/query/execute/largest_tables/dev

# Test connection
curl http://localhost:8080/api/query/execute/connection_test/dev
```

### Specialized Endpoints
```bash
# Get databases as simple array
curl http://localhost:8080/api/query/databases/dev

# Get Snowflake version
curl http://localhost:8080/api/query/version/dev

# Get current role
curl http://localhost:8080/api/query/role/dev

# Get current schema
curl http://localhost:8080/api/query/schema/dev
```

### List Available Queries
```bash
# Get all available queries
curl http://localhost:8080/api/query/available
```

## Adding New Queries

### Step 1: Add to Properties File
Edit `src/main/resources/queries.properties` and add your query:
```properties
query.my_custom_query=SELECT * FROM MY_TABLE WHERE CONDITION = 'VALUE'
```

### Step 2: Add Description (Optional)
Edit `QueryRepository.java` in the `initializeQueryDescriptions()` method:
```java
queryDescriptions.put("my_custom_query", "Description of my custom query");
```

### Step 3: Use the Query
```bash
# Execute your custom query
curl http://localhost:8080/api/query/execute/my_custom_query/dev
```

## Sample Response Formats

### Query Execution Response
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

### Available Queries Response
```json
{
  "success": true,
  "message": "Retrieved 25 available queries",
  "data": {
    "show_databases": "Show all databases",
    "current_version": "Get Snowflake version",
    "database_list": "List databases with details",
    "largest_tables": "Get largest tables",
    "connection_test": "Test connection and get basic info"
  }
}
```

## Benefits of Properties-Based Approach

### 1. Easy Maintenance
- **No Compilation Required**: Modify queries without rebuilding the application
- **Simple Format**: Standard properties file format that any text editor can handle
- **Version Control Friendly**: Easy to track changes in Git

### 2. Flexible Configuration
- **Environment-Specific Queries**: Can be overridden per environment if needed
- **Hot Reload**: Queries can be reloaded without application restart (with additional configuration)
- **External Configuration**: Properties file can be externalized for different deployments

### 3. Better Organization
- **Categorized Queries**: Queries are grouped by purpose in the properties file
- **Clear Naming Convention**: `query.{category}_{operation}` format
- **Documentation**: Comments in properties file explain query purposes

### 4. Scalability
- **Easy Addition**: Simply add new entries to the properties file
- **Bulk Operations**: Multiple queries can be added/modified quickly
- **Team Collaboration**: Different team members can modify queries independently

## File Structure
```
backend/
├── src/main/resources/
│   ├── queries.properties          # SQL queries storage
│   ├── application.properties      # Application configuration
│   ├── application-dev.properties  # Dev environment config
│   ├── application-qa.properties   # QA environment config
│   └── application-stg.properties  # Staging environment config
└── src/main/java/com/datasyncerx/config/
    └── QueryRepository.java        # Loads queries from properties
```

## Error Handling

### Properties File Not Found
If `queries.properties` cannot be loaded, the system falls back to minimal hardcoded queries:
- `show_databases`
- `current_version`
- `current_role`
- `current_schema`

### Invalid Query Key
When requesting a non-existent query:
```json
{
  "success": false,
  "message": "Query 'invalid_query' failed on dev: Query not found: invalid_query"
}
```

This properties-based approach provides a much more maintainable and flexible way to manage SQL queries across your multi-environment DataSyncerX application!
