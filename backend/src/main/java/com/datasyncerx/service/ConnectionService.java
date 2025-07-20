package com.datasyncerx.service;

import com.datasyncerx.dto.ConnectionTestResponse;
import com.datasyncerx.config.ConnectionRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class ConnectionService {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ConnectionRegistry connectionRegistry;

    /**
     * Get DataSource for specific environment dynamically
     */
    private DataSource getDataSourceForEnvironment(String environment) {
        try {
            String beanName = environment.toLowerCase() + "DataSource";
            return applicationContext.getBean(beanName, DataSource.class);
        } catch (Exception e) {
            // Bean not found or not available in current profile
            return null;
        }
    }

    /**
     * Dynamic connection test that works with any environment
     */
    public ConnectionTestResponse testConnection(String environment) throws SQLException {
        long startTime = System.currentTimeMillis();
        
        // Validate environment exists in registry
        if (!connectionRegistry.hasConnection(environment.toLowerCase())) {
            long duration = System.currentTimeMillis() - startTime;
            return new ConnectionTestResponse(false, environment, duration, 
                "Environment '" + environment + "' not found in connection registry");
        }
        
        // Get DataSource for the environment
        DataSource dataSource = getDataSourceForEnvironment(environment.toLowerCase());
        if (dataSource == null) {
            long duration = System.currentTimeMillis() - startTime;
            return new ConnectionTestResponse(false, environment, duration, 
                "DataSource not available for environment '" + environment + "' (profile may not be active)");
        }
        
        // Test the connection
        boolean success = false;
        String message = "";
        
        try (Connection connection = dataSource.getConnection()) {
            if (connection != null && !connection.isClosed()) {
                // Test with a simple query
                try (Statement stmt = connection.createStatement();
                     ResultSet rs = stmt.executeQuery("SELECT CURRENT_VERSION()")) {
                    if (rs.next()) {
                        success = true;
                        message = "Connection successful - Snowflake version: " + rs.getString(1);
                        
                        // Update last used timestamp
                        ConnectionRegistry.ConnectionInfo info = connectionRegistry.getConnection(environment.toLowerCase());
                        if (info != null) {
                            info.updateLastUsed();
                        }
                    }
                }
            }
        } catch (SQLException e) {
            success = false;
            message = "Connection failed: " + e.getMessage();
        }
        
        long duration = System.currentTimeMillis() - startTime;
        return new ConnectionTestResponse(success, environment, duration, message);
    }

    /**
     * Get active connections count for specific environment
     */
    public Integer getActiveConnections(String environment) {
        DataSource dataSource = getDataSourceForEnvironment(environment.toLowerCase());
        if (dataSource == null) {
            return 0;
        }
        
        try (Connection connection = dataSource.getConnection();
             Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM INFORMATION_SCHEMA.SESSIONS WHERE IS_ACTIVE = TRUE")) {
            
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            // Return estimated value based on connection registry
            return 1; // At least one connection if we got here
        }
        
        return 0;
    }

    /**
     * Enhanced connection diagnostics for any environment
     */
    public Map<String, Object> diagnoseConnection(String environment) throws SQLException {
        Map<String, Object> diagnostics = new HashMap<>();
        diagnostics.put("environment", environment.toLowerCase());
        diagnostics.put("timestamp", LocalDateTime.now());
        
        // Check if environment exists in registry
        boolean environmentExists = connectionRegistry.hasConnection(environment.toLowerCase());
        diagnostics.put("environmentRegistered", environmentExists);
        
        if (!environmentExists) {
            diagnostics.put("overallStatus", false);
            diagnostics.put("error", "Environment '" + environment + "' not registered in connection registry");
            return diagnostics;
        }
        
        // Get connection info from registry
        ConnectionRegistry.ConnectionInfo connectionInfo = connectionRegistry.getConnection(environment.toLowerCase());
        Map<String, Object> connectionInfoMap = new HashMap<>();
        connectionInfoMap.put("name", connectionInfo.getName());
        connectionInfoMap.put("url", connectionInfo.getUrl());
        connectionInfoMap.put("username", connectionInfo.getUsername());
        connectionInfoMap.put("role", connectionInfo.getRole());
        connectionInfoMap.put("schema", connectionInfo.getSchema());
        connectionInfoMap.put("maxPoolSize", connectionInfo.getMaxPoolSize());
        connectionInfoMap.put("minIdle", connectionInfo.getMinIdle());
        diagnostics.put("connectionInfo", connectionInfoMap);
        
        // Check if DataSource is available
        DataSource dataSource = getDataSourceForEnvironment(environment.toLowerCase());
        boolean dataSourceAvailable = dataSource != null;
        diagnostics.put("dataSourceAvailable", dataSourceAvailable);
        
        if (!dataSourceAvailable) {
            diagnostics.put("overallStatus", false);
            diagnostics.put("error", "DataSource not available for environment '" + environment + "' (profile may not be active)");
            return diagnostics;
        }
        
        // Test connection
        long startTime = System.currentTimeMillis();
        try (Connection connection = dataSource.getConnection()) {
            long connectionTime = System.currentTimeMillis() - startTime;
            diagnostics.put("connectionSuccessful", true);
            diagnostics.put("connectionTimeMs", connectionTime);
            
            // Test query
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT CURRENT_VERSION(), CURRENT_ROLE(), CURRENT_SCHEMA()")) {
                if (rs.next()) {
                    diagnostics.put("queryTest", true);
                    diagnostics.put("snowflakeVersion", rs.getString(1));
                    diagnostics.put("currentRole", rs.getString(2));
                    diagnostics.put("currentSchema", rs.getString(3));
                }
            }
            
            // Test role and schema
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT CURRENT_WAREHOUSE()")) {
                if (rs.next()) {
                    diagnostics.put("currentWarehouse", rs.getString(1));
                }
            } catch (SQLException e) {
                diagnostics.put("warehouseInfo", "No warehouse assigned or accessible");
            }
            
            diagnostics.put("overallStatus", true);
            
        } catch (SQLException e) {
            diagnostics.put("connectionSuccessful", false);
            diagnostics.put("overallStatus", false);
            diagnostics.put("error", e.getMessage());
            diagnostics.put("sqlState", e.getSQLState());
            diagnostics.put("errorCode", e.getErrorCode());
        }
        
        return diagnostics;
    }
}
