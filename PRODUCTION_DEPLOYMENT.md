# DataSyncerX Production Deployment Configuration

## Environment Variables Required for Production

### Database Configuration
```bash
export SNOWFLAKE_URL="jdbc:snowflake://your-production-server.snowflakecomputing.com"
export SNOWFLAKE_USERNAME="your-prod-username"
export SNOWFLAKE_PASSWORD="your-secure-password"

# ADF Configuration Database
export ADF_CONFIG_SERVER="your-config-server.snowflakecomputing.com"
export ADF_CONFIG_DATABASE="ACDP_CONFIG_DB"
export ADF_CONFIG_USERNAME="your-config-username"
export ADF_CONFIG_PASSWORD="your-config-password"
export ADF_CONFIG_WAREHOUSE="ETL_WH"
export ADF_CONFIG_SCHEMA="CNFG"

# CORS Configuration
export CORS_ALLOWED_ORIGINS="https://your-frontend-domain.com,https://your-admin-domain.com"

# Redis Configuration (if using cache)
export REDIS_HOST="your-redis-host"
export REDIS_PORT="6379"
export REDIS_PASSWORD="your-redis-password"
```

## Docker Deployment

### Backend Dockerfile
```dockerfile
FROM openjdk:17-jdk-slim
VOLUME /tmp
COPY target/datasyncerx-backend-1.0.0.jar app.jar
ENTRYPOINT ["java","-jar","/app.jar","--spring.profiles.active=prod"]
EXPOSE 8080
```

### Frontend Dockerfile
```dockerfile
FROM nginx:alpine
COPY src/pages /usr/share/nginx/html
COPY nginx.conf /etc/nginx/nginx.conf
EXPOSE 80
```

## Azure App Service Deployment

### Application Settings (Azure Portal)
- `SNOWFLAKE_URL`: Your production Snowflake URL
- `SNOWFLAKE_USERNAME`: Production username
- `SNOWFLAKE_PASSWORD`: Production password (use Key Vault)
- `ADF_CONFIG_SERVER`: Config database server
- `ADF_CONFIG_USERNAME`: Config database username
- `ADF_CONFIG_PASSWORD`: Config database password (use Key Vault)
- `SPRING_PROFILES_ACTIVE`: prod

### Build and Deploy Commands
```bash
# Backend
cd backend
mvn clean package -Pprod
az webapp deploy --resource-group your-rg --name your-backend-app --src-path target/datasyncerx-backend-1.0.0.jar

# Frontend
cd ../frontend
zip -r frontend.zip src/
az webapp deploy --resource-group your-rg --name your-frontend-app --src-path frontend.zip
```

## Kubernetes Deployment

### Backend Deployment
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: datasyncerx-backend
spec:
  replicas: 3
  selector:
    matchLabels:
      app: datasyncerx-backend
  template:
    metadata:
      labels:
        app: datasyncerx-backend
    spec:
      containers:
      - name: backend
        image: datasyncerx/backend:latest
        ports:
        - containerPort: 8080
        env:
        - name: SPRING_PROFILES_ACTIVE
          value: "prod"
        - name: SNOWFLAKE_URL
          valueFrom:
            secretKeyRef:
              name: datasyncerx-secrets
              key: snowflake-url
        - name: SNOWFLAKE_USERNAME
          valueFrom:
            secretKeyRef:
              name: datasyncerx-secrets
              key: snowflake-username
        - name: SNOWFLAKE_PASSWORD
          valueFrom:
            secretKeyRef:
              name: datasyncerx-secrets
              key: snowflake-password
```

## Security Checklist

- [ ] All passwords stored in Key Vault/Secrets
- [ ] CORS properly configured for production domains
- [ ] HTTPS enabled
- [ ] Database credentials rotated
- [ ] Environment variables validated
- [ ] Health checks configured
- [ ] Monitoring enabled
- [ ] Backup strategy in place

## Performance Configuration

### JVM Settings
```
-Xms1g -Xmx2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200
```

### Connection Pool Settings
- Maximum pool size: 25
- Minimum idle: 10
- Connection timeout: 30 seconds
- Idle timeout: 15 minutes
- Max lifetime: 1 hour

## Monitoring

### Health Check Endpoints
- `/actuator/health` - Application health
- `/actuator/info` - Application information

### Logging
- Production logs: INFO level
- Log file: `/logs/datasyncerx-prod.log`
- Log rotation: Daily, keep 30 days

## Backup and Recovery

### Database Backup
- Automated daily backups
- Point-in-time recovery available
- Backup retention: 30 days

### Application Backup
- Source code in Git repository
- Container images in registry
- Configuration in Infrastructure as Code
