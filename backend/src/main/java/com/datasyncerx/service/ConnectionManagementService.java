package com.datasyncerx.service;

import com.datasyncerx.config.ConnectionRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

/**
 * Connection Management Service
 * Provides business logic for managing database connections across environments
 */
@Service
public class ConnectionManagementService {
    
    @Autowired
    private ConnectionRegistry connectionRegistry;
    
    @Autowired
    private ApplicationContext applicationContext;
    
    /**
     * Get DataSource for specific environment
     */
    private DataSource getDataSourceForEnvironment(String environment) {
        try {
            String beanName = environment + "DataSource";
            return applicationContext.getBean(beanName, DataSource.class);
        } catch (Exception e) {
            // Bean not found or not available in current profile
            return null;
        }
    }
    
    /**
     * Get all registered connections
     */
    public List<ConnectionSummary> getAllConnections() {
        Map<String, ConnectionRegistry.ConnectionInfo> connections = connectionRegistry.getAllConnections();
        List<ConnectionSummary> summaries = new ArrayList<>();
        
        for (Map.Entry<String, ConnectionRegistry.ConnectionInfo> entry : connections.entrySet()) {
            ConnectionRegistry.ConnectionInfo info = entry.getValue();
            ConnectionSummary summary = new ConnectionSummary();
            summary.setEnvironment(info.getEnvironment());
            summary.setName(info.getName());
            summary.setUrl(info.getUrl());
            summary.setUsername(info.getUsername());
            summary.setRole(info.getRole());
            summary.setSchema(info.getSchema());
            summary.setMaxPoolSize(info.getMaxPoolSize());
            summary.setMinIdle(info.getMinIdle());
            summary.setDescription(info.getDescription());
            summary.setActive(info.isActive());
            summary.setCreatedAt(info.getCreatedAt());
            summary.setLastUsed(info.getLastUsed());
            
            // Test connection status
            summary.setStatus(testConnectionStatus(info.getEnvironment()));
            
            summaries.add(summary);
        }
        
        return summaries;
    }
    
    /**
     * Get connection information for a specific environment
     */
    public ConnectionRegistry.ConnectionInfo getConnection(String environment) {
        return connectionRegistry.getConnection(environment);
    }
    
    /**
     * Test connection status for an environment
     */
    public String testConnectionStatus(String environment) {
        try {
            DataSource dataSource = getDataSourceForEnvironment(environment);
            if (dataSource != null) {
                try (Connection conn = dataSource.getConnection()) {
                    if (conn != null && !conn.isClosed()) {
                        // Update last used timestamp
                        ConnectionRegistry.ConnectionInfo info = connectionRegistry.getConnection(environment);
                        if (info != null) {
                            info.updateLastUsed();
                        }
                        return "CONNECTED";
                    }
                }
            } else {
                return "DATASOURCE_NOT_AVAILABLE";
            }
            return "DISCONNECTED";
        } catch (SQLException e) {
            return "ERROR: " + e.getMessage();
        }
    }
    
    /**
     * Get connection count
     */
    public int getConnectionCount() {
        return connectionRegistry.getConnectionCount();
    }
    
    /**
     * Check if connection exists for environment
     */
    public boolean hasConnection(String environment) {
        return connectionRegistry.hasConnection(environment);
    }
    
    /**
     * Add a new connection (for future environments)
     */
    public void addConnection(String environment, ConnectionRegistry.ConnectionInfo connectionInfo) {
        connectionRegistry.addConnection(environment, connectionInfo);
    }
    
    /**
     * Connection Summary DTO for API responses
     */
    public static class ConnectionSummary {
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
        private String status;
        private long createdAt;
        private long lastUsed;
        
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
        
        public String getStatus() {
            return status;
        }
        
        public void setStatus(String status) {
            this.status = status;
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
    }
}
