# DataSyncerX Java Backend

A comprehensive Java Spring Boot backend application for DataSyncerX that replaces the Node.js backend with enterprise-grade Java architecture.

## 🚀 Features

- **Pure Java Implementation** - Spring Boot framework with enterprise-grade architecture
- **Snowflake JDBC Integration** - Direct JDBC connections to Snowflake environments
- **Multi-Environment Support** - DEV, STG, and QA environment configurations
- **Connection Management** - Advanced connection pooling and caching
- **RESTful API** - Complete REST API compatible with existing frontend
- **Database Operations** - Full database listing, querying, and management
- **Job Management** - ADF, ETL, and PowerBI job triggering and monitoring
- **Security** - Spring Security integration with authentication
- **Caching** - Intelligent database listing cache with TTL
- **Error Handling** - Comprehensive error handling and logging

## 📋 Prerequisites

- **Java 8+** - OpenJDK or Oracle JDK
- **Maven 3.6+** - Apache Maven for build management
- **Snowflake Access** - Valid Snowflake credentials for target environments

## 🛠️ Installation & Setup

### 1. Install Java (if not already installed)
```bash
# Check Java version
java -version

# If not installed, download from:
# https://adoptopenjdk.net/ (recommended)
# or https://www.oracle.com/java/technologies/javase-downloads.html
```

### 2. Install Maven (if not already installed)
```bash
# Check Maven version
mvn -version

# If not installed, download from:
# https://maven.apache.org/download.cgi
```

### 3. Build the Application
```bash
# Navigate to backend directory
cd backend

# Clean and compile
mvn clean compile

# Build JAR file
mvn package -DskipTests
```

### 4. Run the Application

#### Option A: Using Maven
```bash
mvn spring-boot:run
```

#### Option B: Using Batch Files
```bash
# Build the application
build-java-backend.bat

# Start the application
start-java-backend.bat
```

#### Option C: Running JAR directly
```bash
java -jar target/datasyncerx-backend-1.0.0.jar
```

## 🌐 API Endpoints

The Java backend provides the same API endpoints as the Node.js version:

### Connection Management
- `POST /api/connection/test` - Test Snowflake connection
- `POST /api/connection/disconnect` - Close connection
- `GET /api/connection/active` - List active connections

### Database Operations
- `GET /api/databases/{region}` - Get databases for region (DEV/STG/QA)
- `GET /api/databases/{region}/cached` - Get cached databases
- `DELETE /api/databases/cache/{region}` - Clear database cache

### Query Execution
- `POST /api/query/execute` - Execute custom queries

### Job Management
- `POST /api/job/trigger` - Trigger ADF/ETL/PowerBI jobs
- `GET /api/job/status/{jobId}` - Get job execution status

## 🔧 Configuration

### Application Properties (`src/main/resources/application.properties`)
```properties
# Server Configuration
server.port=3001

# Snowflake Configuration
snowflake.driver.class=net.snowflake.client.jdbc.SnowflakeDriver
snowflake.connection.timeout=60000
snowflake.cache.ttl=300000

# CORS Configuration
cors.allowed.origins=http://localhost:3000,http://127.0.0.1:3000
```

### Environment-Specific Configuration

The application supports multiple Snowflake environments:

- **DEV**: `variananalytics_eng.switzerland-north.azure.snowflakecomputing.com`
- **STG**: `shs-varian_stg_azure_eastus.snowflakecomputing.com`
- **QA**: `shs-varian_qa_azure_eastus.snowflakecomputing.com`

## 🔐 Security

- Spring Security integration with basic authentication
- CORS configuration for frontend integration
- Secure credential management
- Connection timeout and session management

## 📊 Architecture

### Core Components

1. **DataSyncerXApplication** - Main Spring Boot application class
2. **SnowflakeConnectionManager** - Core connection management service
3. **ConnectionController** - REST API endpoints for connections
4. **JobController** - Job management and execution
5. **Configuration Classes** - Application configuration and security

### Connection Management

- **Connection Pooling** - Efficient connection reuse
- **Caching Strategy** - 5-minute TTL for database listings
- **Error Handling** - Comprehensive error management
- **Resource Cleanup** - Automatic connection cleanup

## 🧪 Testing

### Unit Tests
```bash
mvn test
```

### Integration Tests
```bash
mvn verify
```

### Manual Testing
```bash
# Test database listing endpoint
curl http://localhost:3001/api/databases/DEV

# Test connection endpoint
curl -X POST http://localhost:3001/api/connection/test \
  -H "Content-Type: application/json" \
  -d '{"region":"DEV","userName":"test","password":"test",...}'
```

## 📈 Performance

### Optimizations
- **Connection Caching** - Reuses database connections
- **Result Caching** - Caches database listings for 5 minutes
- **Async Processing** - Non-blocking request handling
- **Memory Management** - Efficient memory usage with proper cleanup

### Monitoring
- Spring Boot Actuator endpoints
- Health checks at `/actuator/health`
- Metrics at `/actuator/metrics`

## 🔄 Migration from Node.js

### API Compatibility
- **100% Compatible** - Same endpoints and request/response formats
- **Drop-in Replacement** - Frontend requires no changes
- **Feature Parity** - All Node.js features implemented

### Key Improvements
- **Better Performance** - Java's superior performance characteristics
- **Enterprise Ready** - Spring Boot's production-ready features
- **Scalability** - Better handling of concurrent connections
- **Monitoring** - Built-in metrics and health checks

## 🐛 Troubleshooting

### Common Issues

1. **Java Version Issues**
   ```bash
   # Ensure Java 8+ is installed
   java -version
   ```

2. **Maven Build Failures**
   ```bash
   # Clean and rebuild
   mvn clean install
   ```

3. **Port Conflicts**
   ```bash
   # Change port in application.properties
   server.port=3002
   ```

4. **Snowflake Connection Issues**
   - Verify credentials in `SnowflakeConnectionManager.java`
   - Check network connectivity
   - Validate region URLs

### Logs and Debugging
- Application logs: Console output during startup
- Debug mode: Set `logging.level.com.datasyncerx=DEBUG`
- Connection errors: Check JDBC driver and network connectivity

## 📝 Development

### Project Structure
```
backend/
├── src/main/java/com/datasyncerx/
│   ├── DataSyncerXApplication.java
│   ├── config/
│   │   └── SnowflakeConnectionManager.java
│   └── controller/
│       ├── ConnectionController.java
│       └── JobController.java
├── src/main/resources/
│   └── application.properties
├── pom.xml
├── start-java-backend.bat
└── build-java-backend.bat
```

### Adding New Features
1. Create new controller classes in `controller/` package
2. Add service classes in `service/` package
3. Update `pom.xml` for new dependencies
4. Add configuration in `application.properties`

## 🚀 Deployment

### Development
```bash
mvn spring-boot:run
```

### Production
```bash
# Build production JAR
mvn clean package -Pproduction

# Run with production profile
java -jar -Dspring.profiles.active=prod target/datasyncerx-backend-1.0.0.jar
```

## 📞 Support

For issues and questions:
1. Check troubleshooting section above
2. Review application logs
3. Verify Snowflake connectivity
4. Check Java and Maven versions

---

## ✅ Migration Complete!

Your DataSyncerX backend is now running on enterprise-grade Java Spring Boot architecture with full JDBC integration to Snowflake. The application provides the same API interface as the Node.js version while offering improved performance, scalability, and enterprise features.
