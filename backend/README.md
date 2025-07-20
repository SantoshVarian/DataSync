# DataSyncerX Backend

## Overview
This is the Spring Boot backend application for DataSyncerX, providing REST APIs for database management and connection handling.

## Features
- RESTful API endpoints
- Snowflake database integration
- Connection diagnostics
- Health monitoring
- CORS support
- Caching
- Exception handling

## API Endpoints

### Database Operations
- `GET /api/databases/{region}` - Get databases by region
- `GET /api/health` - Health check endpoint

### Connection Management
- `POST /api/connection/test` - Test database connection
- `GET /api/connection/active/{environment}` - Get active connections count
- `GET /api/connection/diagnose/{environment}` - Diagnose connection issues

### Query Execution
- `GET /api/query/execute/{queryKey}/{environment}` - Execute predefined query
- `GET /api/query/databases/{environment}` - Show databases
- `GET /api/query/version/{environment}` - Get Snowflake version
- `GET /api/query/available` - List all available queries

### Connection Registry
- `GET /api/connections` - List all registered connections
- `GET /api/connections/{environment}` - Get specific connection details
- `GET /api/connections/{environment}/test` - Test specific connection

### Job Management
- `POST /api/job/trigger` - Trigger background jobs

## Configuration

### Environment Configuration
The application supports multiple environments with separate configuration files:
- **Development**: `application-dev.properties` (default)
- **QA**: `application-qa.properties`  
- **Staging**: `application-stg.properties`
- **Production**: `application-prod.properties`

See [README-ENVIRONMENTS.md](README-ENVIRONMENTS.md) for detailed environment configuration guide.

### Running with Specific Environment
```bash
# Development (default)
mvn spring-boot:run

# QA Environment
mvn spring-boot:run -Dspring-boot.run.profiles=qa

# Staging Environment  
mvn spring-boot:run -Dspring-boot.run.profiles=stg

# Production Environment
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

### Common Configuration
Main shared configuration is in `src/main/resources/application.properties`

### Query Management
SQL queries are stored in `src/main/resources/queries.properties` using key-value pairs:
- **Properties-Based**: All queries stored in external properties file
- **Easy Maintenance**: Modify queries without code compilation
- **Multi-Environment**: Execute same queries across dev/qa/staging

See [QUERY_PROPERTIES.md](QUERY_PROPERTIES.md) for detailed query management guide.

## Running the Application
```bash
mvn spring-boot:run
```

The application will start on port 8080 by default.

## Database Configuration
Update the following properties in `application.properties`:
- `spring.datasource.url`
- `spring.datasource.username`
- `spring.datasource.password`

## Regions
Supported regions: DEV, STG, QA
