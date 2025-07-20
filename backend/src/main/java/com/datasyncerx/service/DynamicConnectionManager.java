package com.datasyncerx.service;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Dynamic Connection Manager for DV-ETL Operations
 * Manages Snowflake connections based on dynamic UI selections
 */
@Service
public class DynamicConnectionManager {

    private final Map<String, DataSource> dynamicDataSources = new ConcurrentHashMap<>();
    private final Map<String, ConnectionInfo> connectionRegistry = new ConcurrentHashMap<>();
    private final AtomicLong connectionIdGenerator = new AtomicLong(1);

    private static final String SNOWFLAKE_DRIVER = "net.snowflake.client.jdbc.SnowflakeDriver";

    @Autowired
    private ConnectionService connectionService;

    /**
     * Connection Information Container
     */
    public static class ConnectionInfo {
        private String connectionId;
        private String region;
        private String serverUrl;
        private String database;
        private String username;
        private String warehouse;
        private String schema;
        private long createdAt;
        private boolean isActive;

        public ConnectionInfo(String connectionId, String region, String serverUrl, 
                            String database, String username, String warehouse, String schema) {
            this.connectionId = connectionId;
            this.region = region;
            this.serverUrl = serverUrl;
            this.database = database;
            this.username = username;
            this.warehouse = warehouse;
            this.schema = schema;
            this.createdAt = System.currentTimeMillis();
            this.isActive = false;
        }

        // Getters and setters
        public String getConnectionId() { return connectionId; }
        public String getRegion() { return region; }
        public String getServerUrl() { return serverUrl; }
        public String getDatabase() { return database; }
        public String getUserName() { return username; }
        public String getWarehouse() { return warehouse; }
        public String getSchema() { return schema; }
        public long getCreatedAt() { return createdAt; }
        public boolean isActive() { return isActive; }
        public void setActive(boolean active) { this.isActive = active; }

        public String getJdbcUrl() {
            return String.format("jdbc:snowflake://%s?warehouse=%s&db=%s&schema=%s",
                    serverUrl.replace("https://", ""), warehouse, database, schema);
        }
    }

    /**
     * Create or update dynamic connection based on UI selections
     */
    public String createDynamicConnection(String region, String serverUrl, String database, 
                                        String username, String password, String warehouse, String schema) {
        try {
            System.out.println("🔧 Creating dynamic connection for DV-ETL:");
            System.out.println("   Region: " + region);
            System.out.println("   Server: " + serverUrl);
            System.out.println("   Database: " + database);
            System.out.println("   Warehouse: " + warehouse);
            System.out.println("   Schema: " + schema);

            // Generate unique connection ID
            String connectionId = "dv-etl-" + region.toLowerCase() + "-" + connectionIdGenerator.getAndIncrement();

            // Create connection info
            ConnectionInfo connectionInfo = new ConnectionInfo(connectionId, region, serverUrl, 
                                                             database, username, warehouse, schema);

            // Build JDBC URL
            String jdbcUrl = connectionInfo.getJdbcUrl();
            System.out.println("   JDBC URL: " + jdbcUrl);

            // Create DataSource
            DataSource dataSource = DataSourceBuilder.create()
                    .url(jdbcUrl)
                    .username(username)
                    .password(password)
                    .driverClassName(SNOWFLAKE_DRIVER)
                    .build();

            // Test the connection
            try (Connection conn = dataSource.getConnection()) {
                System.out.println("✅ Connection test successful for: " + connectionId);
                connectionInfo.setActive(true);
            }

            // Store the DataSource and connection info
            dynamicDataSources.put(connectionId, dataSource);
            connectionRegistry.put(connectionId, connectionInfo);

            System.out.println("✅ Dynamic connection created successfully: " + connectionId);
            return connectionId;

        } catch (Exception e) {
            System.err.println("❌ Failed to create dynamic connection: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to create dynamic connection: " + e.getMessage());
        }
    }

    /**
     * Get connection by ID
     */
    public Connection getConnection(String connectionId) throws SQLException {
        DataSource dataSource = dynamicDataSources.get(connectionId);
        if (dataSource == null) {
            throw new SQLException("Connection not found: " + connectionId);
        }
        return dataSource.getConnection();
    }

    /**
     * Get connection info by ID
     */
    public ConnectionInfo getConnectionInfo(String connectionId) {
        return connectionRegistry.get(connectionId);
    }

    /**
     * Update existing connection with new parameters
     */
    public String updateConnection(String connectionId, String region, String serverUrl, 
                                 String database, String username, String password, 
                                 String warehouse, String schema) {
        // Remove old connection
        removeConnection(connectionId);
        
        // Create new connection with updated parameters
        return createDynamicConnection(region, serverUrl, database, username, password, warehouse, schema);
    }

    /**
     * Remove connection
     */
    public void removeConnection(String connectionId) {
        ConnectionInfo info = connectionRegistry.remove(connectionId);
        DataSource dataSource = dynamicDataSources.remove(connectionId);
        
        if (info != null) {
            info.setActive(false);
            System.out.println("🗑️ Removed dynamic connection: " + connectionId);
        }
    }

    /**
     * Get all active connections
     */
    public Map<String, ConnectionInfo> getAllConnections() {
        return new ConcurrentHashMap<>(connectionRegistry);
    }

    /**
     * Test connection by ID
     */
    public boolean testConnection(String connectionId) {
        try (Connection conn = getConnection(connectionId)) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("Connection test failed for " + connectionId + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Execute ETL operation using the dynamic connection
     */
    public String executeETL(String connectionId, String etlQuery) {
        try {
            ConnectionInfo info = getConnectionInfo(connectionId);
            if (info == null) {
                throw new RuntimeException("Connection not found: " + connectionId);
            }

            System.out.println("🚀 Executing ETL operation on connection: " + connectionId);
            System.out.println("   Database: " + info.getDatabase());
            System.out.println("   Warehouse: " + info.getWarehouse());
            System.out.println("   ETL Query: " + etlQuery);

            try (Connection conn = getConnection(connectionId)) {
                // Execute the actual ETL query (e.g., EXECUTE TASK T01_LEVEL_ONE;)
                try (Statement stmt = conn.createStatement()) {
                    System.out.println("📝 Executing query: " + etlQuery);
                    
                    // For EXECUTE TASK commands, we use execute() instead of executeQuery()
                    boolean hasResultSet = stmt.execute(etlQuery);
                    
                    if (hasResultSet) {
                        // If there's a result set, process it
                        try (ResultSet rs = stmt.getResultSet()) {
                            StringBuilder result = new StringBuilder();
                            while (rs.next()) {
                                result.append(rs.getString(1)).append("\n");
                            }
                            System.out.println("✅ ETL task executed successfully with result: " + result.toString());
                            return "ETL task executed successfully: " + result.toString().trim();
                        }
                    } else {
                        // For commands like EXECUTE TASK, there might not be a result set
                        int updateCount = stmt.getUpdateCount();
                        System.out.println("✅ ETL task executed successfully. Update count: " + updateCount);
                        return "ETL task '" + etlQuery.trim() + "' executed successfully on " + info.getDatabase();
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("❌ ETL execution failed: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("ETL execution failed: " + e.getMessage());
        }
    }

    /**
     * Get environment password for UI-based connections
     * Password is retrieved dynamically based on region/environment
     */
    private String getEnvironmentPassword(String region) {
        switch (region.toUpperCase()) {
            case "DEV":
                return "Datasyncerx@1234";
            case "QA":
                return "Datasyncerx@1234qa";
            case "STG":
                return "Datasyncstgerx@1234";
            default:
                return "Datasyncerx@1234"; // Default fallback
        }
    }

    /**
     * Create connection using only region and database (auto-populate other fields)
     * This method is for UI-based connections where password is determined by environment
     */
    public String createConnectionFromUI(String region, String database, String username) {
        try {
            System.out.println("🔧 Creating UI-based dynamic connection:");
            System.out.println("   Region: " + region);
            System.out.println("   Database: " + database);
            System.out.println("   Username: " + username);
            
            // Auto-populate server URL based on region
            String serverUrl = getServerUrlForRegion(region);
            System.out.println("   Server URL: " + serverUrl);
            
            // Auto-populate password based on environment
            String password = getEnvironmentPassword(region);
            System.out.println("   Using environment password for: " + region + " (password length: " + 
                              (password != null ? password.length() : "null") + ")");
            
            // Default values
            String warehouse = "ETL_WH";
            String schema = "CNFG";

            System.out.println("   Calling createDynamicConnection with all parameters...");
            return createDynamicConnection(region, serverUrl, database, username, password, warehouse, schema);
            
        } catch (Exception e) {
            System.err.println("❌ Failed to create connection from UI: " + e.getMessage());
            e.printStackTrace(); // Add full stack trace
            throw new RuntimeException("Failed to create connection from UI: " + e.getMessage(), e);
        }
    }

    /**
     * Get server URL for region
     */
    private String getServerUrlForRegion(String region) {
        if (region == null) {
            throw new IllegalArgumentException("Region cannot be null");
        }
        
        switch (region.toUpperCase()) {
            case "DEV":
                return "variananalytics_eng.switzerland-north.azure.snowflakecomputing.com";
            case "QA":
                return "shs-varian_qa_azure_eastus.snowflakecomputing.com";
            case "STG":
                return "shs-varian_stg_azure_eastus.snowflakecomputing.com";
            default:
                throw new IllegalArgumentException("Unknown region: " + region);
        }
    }
}
