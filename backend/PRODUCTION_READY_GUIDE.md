# DataSyncerX Backend - Production Ready

## Build Information
- **Version**: 1.0.0
- **Build Date**: August 2, 2025
- **Java Version**: 8
- **Spring Boot Version**: 2.7.14

## Features Implemented
✅ Complete Azure Data Factory (ADF) Integration via Azure CLI
✅ Multi-environment support (DEV, QA, STG)
✅ Snowflake database connectivity for all environments
✅ ADF Pipeline execution with real Azure API calls
✅ UI-based ADF pipeline triggering
✅ Comprehensive error handling and fallback mechanisms
✅ Production-ready logging and monitoring

## ADF Integration Capabilities
- **Authentication**: Uses existing Azure CLI user authentication
- **Real Pipeline Execution**: Triggers actual Azure Data Factory pipelines
- **Parameter Mapping**: Automatic tenant/site to pipeline parameter conversion
- **Run Tracking**: Captures and returns ADF pipeline run IDs
- **Multi-Environment**: Supports DEV, QA, STG with different Azure subscriptions
- **Error Handling**: Graceful fallback to simulation when pipelines don't exist

## Production Deployment

### Prerequisites
1. Azure CLI installed and user authenticated (`az login`)
2. Java 8+ runtime environment
3. Network access to:
   - Azure Data Factory APIs
   - Snowflake databases
   - Maven repositories (for future updates)

### Environment Configuration
The application supports three environments:

#### DEV Environment
- **Subscription**: `b94558aa-c765-4ee8-9cda-5c486cde1b6a`
- **Resource Group**: `dev01uapneu`
- **Data Factory**: `dev01mthqpl18uapadfneu`
- **Snowflake**: `variananalytics_eng.switzerland-north.azure.snowflakecomputing.com`

#### QA Environment
- **Subscription**: `b94558aa-c765-4ee8-9cda-5c486cde1b6a`
- **Resource Group**: `qa01uapneu`
- **Data Factory**: `qa01mthqpl18uapadfneu`
- **Snowflake**: `shs-varian_qa_azure_eastus.snowflakecomputing.com`

#### STG Environment
- **Subscription**: `6a83df9b-5eeb-42ad-b5d6-b661c6a9224d`
- **Resource Group**: `stg01uapneu`
- **Data Factory**: `stg01mthqpl18uapadfneu`
- **Snowflake**: `shs-varian_stg_azure_eastus.snowflakecomputing.com`

### Running the Application

#### Development Mode
```bash
java -jar target/datasyncerx-backend-1.0.0.jar --spring.profiles.active=dev
```

#### Production Mode
```bash
java -jar target/datasyncerx-backend-1.0.0.jar --spring.profiles.active=prod
```

#### Custom Configuration
```bash
java -jar target/datasyncerx-backend-1.0.0.jar \
  --spring.profiles.active=prod \
  --server.port=8080 \
  --logging.level.com.datasyncerx=INFO
```

## API Endpoints

### ADF Pipeline Execution
- **POST** `/api/adf/pipeline/execute`
- **Body**: 
```json
{
  "region": "DEV",
  "tenantId": "6NYN96",
  "siteCode": "6nyn96",
  "server": "https://variananalytics_eng.switzerland-north.azure.snowflakecomputing.com",
  "database": "VMS_6NYN96_DB"
}
```

### Configuration Management
- **GET** `/api/adf/pipeline/regions` - Get available regions
- **GET** `/api/adf/pipeline/config/{region}` - Get region configuration
- **POST** `/api/adf/site-codes` - Get tenant site codes

### Database Operations
- **GET** `/api/databases/{environment}/cached` - Get cached databases
- **GET** `/api/connection/server-url/{environment}` - Get server URL

## Security Considerations

### Authentication
- Application uses Azure CLI user authentication
- No stored credentials in application
- Relies on user's existing Azure permissions

### Network Security
- All Azure API calls use HTTPS
- Database connections use encrypted channels
- No sensitive data logged in production

### Authorization
- User must have appropriate Azure Data Factory permissions
- Database access controlled by environment-specific credentials

## Monitoring and Logging

### Log Levels
- **INFO**: Normal operations, pipeline executions
- **DEBUG**: Detailed Azure CLI output (disabled in production)
- **ERROR**: Failures, authentication issues
- **WARN**: Fallback scenarios, permission issues

### Key Metrics to Monitor
- ADF Pipeline execution success/failure rates
- Database connection health
- Azure CLI authentication status
- Response times for API endpoints

## Troubleshooting

### Common Issues

#### "Authentication required: Please run 'az login'"
**Solution**: Ensure Azure CLI is installed and user is logged in
```bash
az login
az account show
```

#### "AuthorizationFailed" for STG environment
**Solution**: User needs permissions for STG subscription `6a83df9b-5eeb-42ad-b5d6-b661c6a9224d`

#### "Entity [PipelineName] not found"
**Solution**: Pipeline doesn't exist in target Data Factory - check pipeline naming convention

#### SSL Certificate Issues
**Solution**: Use the provided `mvn-ssl-fix.bat` script or bypass SSL in development

## Development Notes

### Code Structure
- **Controllers**: REST API endpoints
- **Services**: Business logic and Azure CLI integration
- **Configuration**: Environment-specific settings
- **DTOs**: Data transfer objects for API communication

### Key Classes
- `AzureCLIADFService`: Azure Data Factory integration
- `ADFPipelineController`: REST API for pipeline operations
- `ADFConfigurationService`: Environment configuration management
- `DatabaseController`: Database connectivity operations

## Future Enhancements
- [ ] Azure Service Principal authentication option
- [ ] Pipeline status monitoring dashboard
- [ ] Batch pipeline execution capabilities
- [ ] Enhanced error reporting and notifications
- [ ] Performance metrics collection
- [ ] Auto-retry mechanisms for failed pipelines

## Support
For technical support or questions about this application, contact the DataSyncerX development team.

---
**Build Status**: ✅ Production Ready
**Last Updated**: August 2, 2025
