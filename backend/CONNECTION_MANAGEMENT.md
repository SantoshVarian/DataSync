# Connection Management System

## Overview
The Connection Management System provides a centralized way to manage database connections across different environments (dev, qa, staging, production). It includes configuration management, connection testing, and monitoring capabilities.

## Architecture

### Components
1. **ConnectionManager** - Core configuration class that manages environment-specific connections
2. **ConnectionManagementService** - Service layer for business logic
3. **ConnectionManagementController** - REST API endpoints for connection management
4. **ConnectionRegistry** - Registry to store and manage connection configurations

## Current Configuration

### Development Environment Connection
The system is currently configured with one connection for the development environment:

```
Environment: dev
Name: Development Snowflake
URL: jdbc:snowflake://SHS-VARIANANALYTICS_ENGINE-DEV.snowflakecomputing.com
Username: Datasync
Role: ACDP_FLYWAY_ROLE
Schema: CNFG
Max Pool Size: 5
Min Idle: 2
```

## API Endpoints

### 1. Get All Connections
```http
GET /api/connections
```
**Description**: Retrieves all registered connections with their status
**Response**: List of connection summaries including connection status

### 2. Get Specific Connection
```http
GET /api/connections/{environment}
```
**Description**: Get detailed information about a specific environment's connection
**Parameters**: 
- `environment` - The environment name (e.g., "dev", "qa", "stg", "prod")

### 3. Test Connection
```http
GET /api/connections/{environment}/test
```
**Description**: Test the connection status for a specific environment
**Parameters**: 
- `environment` - The environment name to test

### 4. Connection Statistics
```http
GET /api/connections/stats
```
**Description**: Get overall connection statistics and metrics

## Usage Examples

### List All Connections
```bash
curl http://localhost:8080/api/connections
```

### Test Development Connection
```bash
curl http://localhost:8080/api/connections/dev/test
```

### Get Development Connection Details
```bash
curl http://localhost:8080/api/connections/dev
```

### Get Connection Statistics
```bash
curl http://localhost:8080/api/connections/stats
```

## Response Format

All API responses follow this format:
```json
{
  "success": true|false,
  "message": "Description of the result",
  "data": { ... response data ... }
}
```

### Sample Response - All Connections
```json
{
  "success": true,
  "message": "Retrieved 1 connection(s) successfully",
  "data": [
    {
      "environment": "dev",
      "name": "Development Snowflake",
      "url": "jdbc:snowflake://SHS-VARIANANALYTICS_ENGINE-DEV.snowflakecomputing.com",
      "username": "Datasync",
      "role": "ACDP_FLYWAY_ROLE",
      "schema": "CNFG",
      "maxPoolSize": 5,
      "minIdle": 2,
      "description": "Development environment connection with ACDP_FLYWAY_ROLE and CNFG schema",
      "active": true,
      "status": "CONNECTED",
      "createdAt": 1642147200000,
      "lastUsed": 1642147200000
    }
  ]
}
```

### Sample Response - Connection Test
```json
{
  "success": true,
  "message": "Connection test successful for dev",
  "data": {
    "environment": "dev",
    "status": "CONNECTED",
    "connectionName": "Development Snowflake",
    "url": "jdbc:snowflake://SHS-VARIANANALYTICS_ENGINE-DEV.snowflakecomputing.com",
    "username": "Datasync",
    "role": "ACDP_FLYWAY_ROLE",
    "schema": "CNFG",
    "lastUsed": 1642147200000,
    "isConnected": true
  }
}
```

## Adding New Environments

To add new environments (qa, staging, production), you can:

1. **Create Profile-Specific Configuration**: Add new `@Profile` annotated configuration classes in `ConnectionManager`
2. **Register in ConnectionRegistry**: Add the new connection to the registry
3. **Create Environment Properties**: Add corresponding `application-{env}.properties` files
4. **Update DataSource Beans**: Create environment-specific DataSource beans

### Example: Adding QA Environment
```java
@Configuration
@Profile("qa")
public static class QaConnectionConfig {
    
    @Bean(name = "qaDataSource")
    public DataSource qaDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:snowflake://QA-INSTANCE.snowflakecomputing.com");
        config.setUsername("QA_User");
        config.setPassword("QA_Password");
        // ... other configurations
        return new HikariDataSource(config);
    }
}
```

## Features

### Connection Monitoring
- Real-time connection status checking
- Last used timestamp tracking
- Connection pool monitoring

### Environment Isolation
- Separate connection pools per environment
- Environment-specific configurations
- Profile-based activation

### Security
- Password masking in responses
- Role-based access control support
- Secure connection parameter handling

### Extensibility
- Easy addition of new environments
- Configurable connection parameters
- Plugin-style architecture for different database types

## Configuration Properties

The connection manager reads from environment-specific property files:
- `application-dev.properties` - Development configuration
- `application-qa.properties` - QA configuration (future)
- `application-stg.properties` - Staging configuration (future)
- `application-prod.properties` - Production configuration (future)

## Best Practices

1. **Environment Separation**: Keep credentials and configurations separate for each environment
2. **Connection Testing**: Regularly test connections using the test endpoints
3. **Monitoring**: Monitor connection statistics and pool usage
4. **Security**: Use environment variables for sensitive data in production
5. **Documentation**: Keep connection configurations documented and up-to-date

## Troubleshooting

### Common Issues
1. **Connection Failed**: Check credentials and network connectivity
2. **Role/Schema Issues**: Verify role assignments and schema permissions
3. **Pool Exhaustion**: Monitor connection pool metrics and adjust pool sizes
4. **Profile Not Active**: Ensure correct Spring profile is activated

### Debug Steps
1. Check active Spring profile: Look for "The following profiles are active:" in logs
2. Test connection: Use `/api/connections/{env}/test` endpoint
3. Check configuration: Review environment-specific property files
4. Monitor pools: Check Hikari connection pool metrics
