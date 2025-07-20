# Environment Configuration Guide

This document explains how to use the environment-specific configuration files for the DataSyncerX backend application.

## Available Environments

The application supports four environments, each with its own configuration file:

### 1. Development (dev)
- **File**: `application-dev.properties`
- **Database**: Development Snowflake instance (Original user configuration)
- **Profile**: `dev`
- **Credentials**: Uses original user-provided credentials (Datasync/Datasync123!)
- **Features**: 
  - Debug logging enabled
  - Mock data enabled
  - All actuator endpoints exposed
  - Permissive CORS settings
  - Database schema auto-creation

### 2. QA (qa)
- **File**: `application-qa.properties`
- **Database**: QA Snowflake instance  
- **Profile**: `qa`
- **Features**:
  - Test data cleanup enabled
  - Mock data enabled for testing
  - Security and audit enabled
  - Database schema updates allowed

### 3. Staging (stg)
- **File**: `application-stg.properties`
- **Database**: Staging Snowflake instance
- **Profile**: `stg`
- **Features**:
  - Production-like configuration
  - Security and audit enabled
  - Caffeine cache implementation
  - Limited actuator endpoints

### 4. Production (prod)
- **File**: `application-prod.properties`
- **Database**: Production Snowflake instance
- **Profile**: `prod`
- **Features**:
  - Maximum security settings
  - Redis cache implementation
  - Minimal logging and debugging
  - Environment variables for sensitive data

## How to Run with Specific Environment

### Using Maven
```bash
# Development
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# QA
mvn spring-boot:run -Dspring-boot.run.profiles=qa

# Staging
mvn spring-boot:run -Dspring-boot.run.profiles=stg

# Production
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

### Using JAR file
```bash
# Development
java -jar -Dspring.profiles.active=dev target/datasyncerx-backend-1.0.jar

# QA
java -jar -Dspring.profiles.active=qa target/datasyncerx-backend-1.0.jar

# Staging
java -jar -Dspring.profiles.active=stg target/datasyncerx-backend-1.0.jar

# Production
java -jar -Dspring.profiles.active=prod target/datasyncerx-backend-1.0.jar
```

### Using Environment Variables
```bash
# Set environment variable
export SPRING_PROFILES_ACTIVE=dev
java -jar target/datasyncerx-backend-1.0.jar
```

### Using IDE
In your IDE (IntelliJ IDEA, Eclipse, VS Code), set the following VM options or program arguments:
```
-Dspring.profiles.active=dev
```

## Environment-Specific Settings

### Database Connections
Each environment connects to a different Snowflake instance:
- **Dev**: `aba55591.us-central1.gcp.snowflakecomputing.com` (Original user configuration)
- **QA**: `qa55591.us-west2.gcp.snowflakecomputing.com`
- **Staging**: `stg55591.us-east1.gcp.snowflakecomputing.com`
- **Production**: `prod55591.us-central1.gcp.snowflakecomputing.com`

### Connection Pool Sizing
- **Dev**: 5 max connections (smaller for local development)
- **QA**: 8 max connections (moderate for testing)
- **Staging**: 15 max connections (higher for load testing)
- **Production**: 25 max connections (maximum for high availability)

### Cache Configuration
- **Dev**: Simple cache with 10-second TTL
- **QA**: Simple cache with 45-second TTL
- **Staging**: Caffeine cache with 30-minute expiration
- **Production**: Redis cache with 2-minute TTL

### Security Settings
- **Dev**: Disabled for easy development
- **QA/Staging/Prod**: Enabled with audit logging

## Configuration Overrides

You can override any property using environment variables or command line arguments:

### Environment Variables
```bash
export DATASYNCERX_DB_PASSWORD=your-secure-password
export REDIS_HOST=redis.company.com
export REDIS_PASSWORD=redis-password
```

### Command Line Arguments
```bash
java -jar app.jar --spring.datasource.password=newpassword --server.port=9090
```

## Default Behavior

- If no profile is specified, the application defaults to the `dev` profile
- The main `application.properties` file contains common settings shared across all environments
- Environment-specific files override the common settings

## Best Practices

1. **Never commit sensitive data** like passwords to version control
2. **Use environment variables** for sensitive configuration in production
3. **Test configuration changes** in dev/qa before deploying to staging/production
4. **Monitor application logs** to ensure the correct profile is being loaded
5. **Use different database credentials** for each environment

## Troubleshooting

### Check Active Profile
The application logs will show which profile is active on startup:
```
The following profiles are active: dev
```

### Verify Configuration
Use the `/actuator/env` endpoint (if enabled) to see the current configuration:
```bash
curl http://localhost:8080/actuator/env
```

### Common Issues
- **Profile not loading**: Check spelling of profile name
- **Database connection failed**: Verify credentials and network access
- **Cache errors**: Ensure Redis is running for production profile
