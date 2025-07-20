package com.datasyncerx.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry class to hold all connection configurations.
 * This maintains the connection metadata for different environments.
 */
@Component
public class ConnectionRegistry {
    
    private final Map<String, ConnectionInfo> connections = new HashMap<>();
    
    @Autowired
    private SnowflakeProperties snowflakeProperties;
    
    public ConnectionRegistry() {
        // Register all environment connections on startup
        registerDevConnection();
        registerQaConnection();
        registerStgConnection();
    }
    
    private void registerDevConnection() {
        ConnectionInfo devConnection = new ConnectionInfo();
        devConnection.setEnvironment("dev");
        devConnection.setName("Development Snowflake");
        devConnection.setUrl("jdbc:snowflake://SHS-VARIANANALYTICS_ENGINE-DEV.snowflakecomputing.com");
        devConnection.setUsername("Datasync");
        devConnection.setRole("ACDP_FLYWAY_ROLE");
        devConnection.setSchema("CNFG");
        devConnection.setMaxPoolSize(5);
        devConnection.setMinIdle(2);
        devConnection.setDescription("Development environment connection with ACDP_FLYWAY_ROLE and CNFG schema");
        devConnection.setActive(true);
        
        connections.put("dev", devConnection);
    }
    
    private void registerQaConnection() {
        ConnectionInfo qaConnection = new ConnectionInfo();
        qaConnection.setEnvironment("qa");
        qaConnection.setName("QA Snowflake");
        qaConnection.setUrl("jdbc:snowflake://SHS-VARIANANALYTICS_ENGINE-QA.snowflakecomputing.com");
        qaConnection.setUsername("Datasyncqa");
        qaConnection.setRole("ACDP_FLYWAY_ROLE");
        qaConnection.setSchema("CNFG");
        qaConnection.setMaxPoolSize(8);
        qaConnection.setMinIdle(3);
        qaConnection.setDescription("QA environment connection with ACDP_FLYWAY_ROLE and CNFG schema");
        qaConnection.setActive(true);
        
        connections.put("qa", qaConnection);
    }
    
    private void registerStgConnection() {
        ConnectionInfo stgConnection = new ConnectionInfo();
        stgConnection.setEnvironment("stg");
        stgConnection.setName("Staging Snowflake");
        stgConnection.setUrl("jdbc:snowflake://SHS-VARIANANALYTICS_ENGINE-STG.snowflakecomputing.com");
        stgConnection.setUsername("Datasyncstg");
        stgConnection.setRole("ACDP_FLYWAY_ROLE");
        stgConnection.setSchema("CNFG");
        stgConnection.setMaxPoolSize(15);
        stgConnection.setMinIdle(5);
        stgConnection.setDescription("Staging environment connection with ACDP_FLYWAY_ROLE and CNFG schema");
        stgConnection.setActive(true);
        
        connections.put("stg", stgConnection);
    }
    
    public ConnectionInfo getConnection(String environment) {
        return connections.get(environment);
    }
    
    public Map<String, ConnectionInfo> getAllConnections() {
        return new HashMap<>(connections);
    }
    
    public void addConnection(String environment, ConnectionInfo connectionInfo) {
        connections.put(environment, connectionInfo);
    }
    
    public boolean hasConnection(String environment) {
        return connections.containsKey(environment);
    }
    
    public int getConnectionCount() {
        return connections.size();
    }
    
    /**
     * Connection Information Model
     */
    public static class ConnectionInfo {
        private String environment;
        private String name;
        private String url;
        private String username;
        private String role;
        private String schema;
        private int maxPoolSize;
        private int minIdle;
        private String description;
        private boolean active;
        private long createdAt;
        private long lastUsed;
        
        public ConnectionInfo() {
            this.createdAt = System.currentTimeMillis();
            this.lastUsed = System.currentTimeMillis();
        }
        
        // Getters and Setters
        public String getEnvironment() {
            return environment;
        }
        
        public void setEnvironment(String environment) {
            this.environment = environment;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
        
        public String getUrl() {
            return url;
        }
        
        public void setUrl(String url) {
            this.url = url;
        }
        
        public String getUsername() {
            return username;
        }
        
        public void setUsername(String username) {
            this.username = username;
        }
        
        public String getRole() {
            return role;
        }
        
        public void setRole(String role) {
            this.role = role;
        }
        
        public String getSchema() {
            return schema;
        }
        
        public void setSchema(String schema) {
            this.schema = schema;
        }
        
        public int getMaxPoolSize() {
            return maxPoolSize;
        }
        
        public void setMaxPoolSize(int maxPoolSize) {
            this.maxPoolSize = maxPoolSize;
        }
        
        public int getMinIdle() {
            return minIdle;
        }
        
        public void setMinIdle(int minIdle) {
            this.minIdle = minIdle;
        }
        
        public String getDescription() {
            return description;
        }
        
        public void setDescription(String description) {
            this.description = description;
        }
        
        public boolean isActive() {
            return active;
        }
        
        public void setActive(boolean active) {
            this.active = active;
        }
        
        public long getCreatedAt() {
            return createdAt;
        }
        
        public void setCreatedAt(long createdAt) {
            this.createdAt = createdAt;
        }
        
        public long getLastUsed() {
            return lastUsed;
        }
        
        public void setLastUsed(long lastUsed) {
            this.lastUsed = lastUsed;
        }
        
        public void updateLastUsed() {
            this.lastUsed = System.currentTimeMillis();
        }
        
        @Override
        public String toString() {
            return String.format("ConnectionInfo{environment='%s', name='%s', url='%s', username='%s', role='%s', schema='%s', active=%s}", 
                environment, name, url, username, role, schema, active);
        }
    }
}
