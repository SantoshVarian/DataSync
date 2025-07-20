package com.datasyncerx.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.boot.jdbc.DataSourceBuilder;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class DatabaseService {

    @Autowired(required = false)
    private DataSource dataSource;

    @Autowired
    private ApplicationContext applicationContext;

    /**
     * Fetch databases from the current active environment's DataSource
     */
    public List<String> fetchDatabases() {
        List<String> databases = new ArrayList<>();

        System.out.println("=== DEBUG: Starting fetchDatabases() ===");
        
        // Check if dataSource is null
        if (dataSource == null) {
            System.err.println("ERROR: DataSource is null! Spring dependency injection failed.");
            throw new RuntimeException("DataSource is not initialized");
        }

        try {
            System.out.println("DEBUG: Getting connection from DataSource...");
            Connection conn = dataSource.getConnection();
            System.out.println("DEBUG: Connection obtained successfully: " + conn.getClass().getName());
            System.out.println("DEBUG: Connection URL: " + conn.getMetaData().getURL());
            System.out.println("DEBUG: Database Product: " + conn.getMetaData().getDatabaseProductName());
            System.out.println("DEBUG: Driver Name: " + conn.getMetaData().getDriverName());
            
            try {
                System.out.println("DEBUG: Creating statement...");
                Statement stmt = conn.createStatement();
                
                System.out.println("DEBUG: Executing 'SHOW DATABASES' query...");
                ResultSet rs = stmt.executeQuery("SHOW DATABASES");
                
                System.out.println("DEBUG: Processing result set...");
                
                // Debug: Check all columns in the result set
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();
                System.out.println("DEBUG: Number of columns: " + columnCount);
                for (int i = 1; i <= columnCount; i++) {
                    System.out.println("DEBUG: Column " + i + ": " + metaData.getColumnName(i) + " (" + metaData.getColumnTypeName(i) + ")");
                }
                
                int count = 0;
                while (rs.next()) {
                    // Debug: Show all column values for the first few rows
                    if (count < 3) {
                        System.out.println("DEBUG: Row " + (count + 1) + " values:");
                        for (int i = 1; i <= columnCount; i++) {
                            System.out.println("  Column " + i + " (" + metaData.getColumnName(i) + "): " + rs.getString(i));
                        }
                    }
                    
                    // Try to get database name from second column (name column in SHOW DATABASES)
                    String databaseName = rs.getString(2);
                    System.out.println("DEBUG: Found database: " + databaseName);
                    
                    if (databaseName != null && !databaseName.trim().isEmpty()) {
                        databases.add(databaseName.trim());
                        count++;
                    }
                }
                
                System.out.println("DEBUG: Total databases found: " + count);
                rs.close();
                stmt.close();
                
            } finally {
                conn.close();
                System.out.println("DEBUG: Connection closed successfully");
            }

        } catch (SQLException e) {
            // Enhanced error logging
            System.err.println("=== SQL ERROR DETAILS ===");
            System.err.println("Error Code: " + e.getErrorCode());
            System.err.println("SQL State: " + e.getSQLState());
            System.err.println("Error Message: " + e.getMessage());
            System.err.println("==========================");
            e.printStackTrace();
            
            // Return some fallback databases for testing
            System.out.println("DEBUG: Adding fallback databases due to error");
            databases.add("INFORMATION_SCHEMA");
            databases.add("PUBLIC");
            databases.add("ERROR_FALLBACK_DB");
            
            // Re-throw the exception to let the controller handle it
            throw new RuntimeException("Failed to fetch databases from Snowflake: " + e.getMessage(), e);
        }

        System.out.println("=== DEBUG: fetchDatabases() completed ===");
        return databases;
    }

    /**
     * Fetch databases from a specific environment
     */
    public List<String> fetchDatabasesByEnvironment(String environment) {
        List<String> databases = new ArrayList<>();
        
        System.out.println("=== FETCHING DATABASES FOR ENVIRONMENT: " + environment + " ===");
        
        // For development testing, if QA or STG environments fail, return meaningful error data
        if ("QA".equalsIgnoreCase(environment) || "STG".equalsIgnoreCase(environment)) {
            try {
                return fetchDatabasesFromEnvironment(environment);
            } catch (Exception e) {
                System.err.println("WARNING: " + environment + " environment is not accessible: " + e.getMessage());
                // Return error databases to indicate the problem to the UI
                databases.add("ERROR_" + environment + "_NOT_ACCESSIBLE");
                databases.add("CHECK_CREDENTIALS_FOR_" + environment);
                databases.add("SNOWFLAKE_" + environment + "_UNAVAILABLE");
                return databases;
            }
        }
        
        // For DEV environment, proceed normally
        return fetchDatabasesFromEnvironment(environment);
    }
    
    /**
     * Internal method to fetch databases from environment - can throw exceptions
     */
    private List<String> fetchDatabasesFromEnvironment(String environment) {
        List<String> databases = new ArrayList<>();
        
        // Get environment-specific DataSource
        DataSource envDataSource = getDataSourceForEnvironment(environment);
        
        if (envDataSource == null) {
            String errorMsg = "No DataSource found for environment: " + environment;
            System.err.println("ERROR: " + errorMsg);
            throw new IllegalArgumentException(errorMsg);
        }

        try (Connection conn = envDataSource.getConnection()) {
            System.out.println("DEBUG: Successfully connected to " + environment + " environment");
            System.out.println("DEBUG: Connection URL: " + conn.getMetaData().getURL());
            System.out.println("DEBUG: Connected User: " + conn.getMetaData().getUserName());
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SHOW DATABASES")) {

                System.out.println("DEBUG: Executing SHOW DATABASES query for " + environment);
                int count = 0;
                while (rs.next()) {
                    // Use column 2 for database name, not column 1 (which contains timestamps)
                    String databaseName = rs.getString(2);
                    if (databaseName != null && !databaseName.trim().isEmpty()) {
                        databases.add(databaseName.trim());
                        count++;
                        if (count <= 5) { // Log first 5 databases
                            System.out.println("DEBUG: Found database [" + count + "]: " + databaseName);
                        }
                    }
                }
                System.out.println("DEBUG: Total databases found in " + environment + ": " + count);
            }

        } catch (SQLException e) {
            String errorMsg = "Failed to fetch databases for environment " + environment + ": " + e.getMessage();
            System.err.println("=== SQL ERROR for " + environment + " ===");
            System.err.println("Error Code: " + e.getErrorCode());
            System.err.println("SQL State: " + e.getSQLState());
            System.err.println("Error Message: " + e.getMessage());
            System.err.println("========================================");
            e.printStackTrace();
            throw new RuntimeException(errorMsg, e);
        } catch (Exception e) {
            String errorMsg = "Unexpected error while fetching databases for environment " + environment + ": " + e.getMessage();
            System.err.println("ERROR: " + errorMsg);
            e.printStackTrace();
            throw new RuntimeException(errorMsg, e);
        }

        return databases;
    }

    /**
     * Get DataSource for specific environment
     */
    private DataSource getDataSourceForEnvironment(String environment) {
        try {
            System.out.println("=== Creating DataSource for environment: " + environment + " ===");
            
            String url, username, password;
            
            // Environment-specific configurations
            switch (environment.toUpperCase()) {
                case "DEV":
                    url = "jdbc:snowflake://variananalytics_eng.switzerland-north.azure.snowflakecomputing.com";
                    username = "Datasync";
                    password = "Datasyncerx@1234";
                    break;
                case "QA":
                    url = "jdbc:snowflake://shs-varian_qa_azure_eastus.snowflakecomputing.com";
                    username = "Datasyncqa";
                    password = "Datasyncerx@1234qa";
                    break;
                case "STG":
                    url = "jdbc:snowflake://shs-varian_stg_azure_eastus.snowflakecomputing.com";
                    username = "Datasync";
                    password = "Datasyncstgerx@1234";
                    break;
                default:
                    System.err.println("ERROR: Unknown environment: " + environment);
                    return null;
            }
            
            System.out.println("DEBUG: Creating DataSource for " + environment);
            System.out.println("DEBUG: URL: " + url);
            System.out.println("DEBUG: Username: " + username);
            
            // Create DataSource using DataSourceBuilder
            DataSource ds = DataSourceBuilder.create()
                    .url(url)
                    .username(username)
                    .password(password)
                    .driverClassName("net.snowflake.client.jdbc.SnowflakeDriver")
                    .build();
            
            System.out.println("DEBUG: DataSource created successfully for " + environment);
            return ds;
            
        } catch (Exception e) {
            System.err.println("Error creating DataSource for environment " + environment + ": " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Test database connection for current environment
     */
    public boolean testDatabaseConnection() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(30);
        } catch (SQLException e) {
            System.err.println("Database connection test failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Test database connection for specific environment
     */
    public boolean testDatabaseConnection(String environment) {
        DataSource envDataSource = getDataSourceForEnvironment(environment);
        
        if (envDataSource == null) {
            return false;
        }
        
        try (Connection connection = envDataSource.getConnection()) {
            return connection.isValid(30);
        } catch (SQLException e) {
            System.err.println("Database connection test failed for environment " + environment + ": " + e.getMessage());
            return false;
        }
    }
}
