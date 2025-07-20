package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import com.datasyncerx.service.DynamicConnectionManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.jdbc.DataSourceBuilder;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * ADF Controller for Azure Data Factory operations
 * Handles site code queries and ADF-specific functionality
 */
@RestController
@RequestMapping("/api/adf")
@CrossOrigin(origins = "*")
public class ADFController {

    @Autowired
    private DynamicConnectionManager dynamicConnectionManager;

    /**
     * Fetch site codes for a specific tenant from Snowflake
     * POST /api/adf/site-codes/{environment}
     */
    @PostMapping("/site-codes/{environment}")
    public ResponseEntity<ApiResponse<List<String>>> fetchSiteCodes(
            @PathVariable String environment,
            @RequestBody SiteCodeRequest request) {
        try {
            System.out.println("🔍 ADF: Fetching site codes for tenant: " + request.getTenantId() + " in environment: " + environment);
            System.out.println("   Query: " + request.getQuery());

            // Create a temporary connection to ACDP_CONFIG_DB for the query using the specified environment
            String connectionId = createTempConfigConnection(request.getTenantId(), environment);
            
            List<String> siteCodes = new ArrayList<>();
            
            if (connectionId.equals("direct-stg-connection")) {
                // Handle STG with direct connection like DatabaseService
                System.out.println("📝 ADF: Using direct STG connection for site code query...");
                siteCodes = executeSTGQuery(request.getQuery());
            } else {
                // Use DynamicConnectionManager for other environments
                try (Connection conn = dynamicConnectionManager.getConnection(connectionId)) {
                    try (PreparedStatement stmt = conn.prepareStatement(request.getQuery())) {
                        
                        System.out.println("📝 ADF: Executing site code query on " + environment + " environment...");
                        
                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                String siteCode = rs.getString(1); // Get first column
                                if (siteCode != null && !siteCode.trim().isEmpty()) {
                                    siteCodes.add(siteCode.trim());
                                    System.out.println("   Found site code: " + siteCode);
                                }
                            }
                        }
                    }
                } finally {
                    // Clean up temporary connection (except for direct STG connection)
                    if (!connectionId.equals("direct-stg-connection")) {
                        dynamicConnectionManager.removeConnection(connectionId);
                    }
                }
            }

            ApiResponse<List<String>> response = new ApiResponse<>();
            
            // If no site codes found in database, return error instead of mock data
            if (siteCodes.isEmpty()) {
                System.out.println("❌ ADF: No site codes found in database for tenant: " + request.getTenantId() + " in " + environment);
                response.setSuccess(false);
                response.setMessage("No site codes found for tenant '" + request.getTenantId() + "' in " + environment + " environment. Please verify the tenant ID exists in the TENANTINFO table.");
                response.setData(new ArrayList<>());
            } else {
                System.out.println("✅ ADF: Found " + siteCodes.size() + " site codes for tenant: " + request.getTenantId() + " in " + environment);
                response.setSuccess(true);
                response.setMessage("Site codes fetched successfully from " + environment + " environment");
                response.setData(siteCodes);
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("❌ ADF: Site code fetch failed for " + environment + ": " + e.getMessage());
            System.err.println("❌ ADF: Exception type: " + e.getClass().getSimpleName());
            e.printStackTrace();

            ApiResponse<List<String>> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to fetch site codes from " + environment + " environment: " + e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Create temporary connection to ACDP_CONFIG_DB for queries based on environment
     */
    private String createTempConfigConnection(String tenantId, String environment) {
        try {
            String serverUrl, database, username, password, warehouse, schema;
            
            // Use environment-specific configuration from properties files
            switch (environment.toUpperCase()) {
                case "DEV":
                    serverUrl = "variananalytics_eng.switzerland-north.azure.snowflakecomputing.com";
                    database = "ACDP_CONFIG_DB";
                    username = "Datasync";
                    password = "Datasyncerx@1234";
                    warehouse = "ETL_WH";
                    schema = "CNFG";
                    break;
                case "STG":
                    // Use direct connection like DatabaseService for STG
                    System.out.println("🔧 ADF: Creating direct STG connection (bypassing DynamicConnectionManager)");
                    return createDirectSTGConnection();
                case "QA":
                    serverUrl = "shs-varian_qa_azure_eastus.snowflakecomputing.com";
                    database = "ACDP_CONFIG_DB";
                    username = "Datasyncqa";
                    password = "Datasyncerx@1234qa";
                    warehouse = "ETL_WH";
                    schema = "CNFG";
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported environment: " + environment + ". Supported values: DEV, STG, QA");
            }

            System.out.println("🔧 ADF: Creating temporary connection to ACDP_CONFIG_DB for " + environment + " environment");
            System.out.println("   Server: " + serverUrl);
            System.out.println("   Database: " + database);
            System.out.println("   Username: " + username);
            System.out.println("   Schema: " + schema);
            System.out.println("   Warehouse: " + warehouse);
            
            return dynamicConnectionManager.createDynamicConnection(
                environment, serverUrl, database, username, password, warehouse, schema
            );
            
        } catch (Exception e) {
            System.err.println("❌ ADF: Failed to create config connection for " + environment + ": " + e.getMessage());
            System.err.println("❌ ADF: Exception type: " + e.getClass().getSimpleName());
            e.printStackTrace();
            throw new RuntimeException("Failed to create config connection for " + environment + ": " + e.getMessage());
        }
    }

    /**
     * Create direct STG connection using the same approach as DatabaseService
     */
    private String createDirectSTGConnection() {
        // For STG, return a placeholder connection ID and handle the connection directly in fetchSiteCodes
        return "direct-stg-connection";
    }

    /**
     * Execute query on STG using direct connection (same approach as DatabaseService)
     */
    private List<String> executeSTGQuery(String query) {
        List<String> siteCodes = new ArrayList<>();
        
        String url = "jdbc:snowflake://shs-varian_stg_azure_eastus.snowflakecomputing.com";
        String username = "Datasync";
        String password = "Datasyncstgerx@1234";
        
        System.out.println("🔧 ADF: Creating direct STG connection");
        System.out.println("   URL: " + url);
        System.out.println("   Username: " + username);
        
        try {
            // Create DataSource using the same approach as DatabaseService
            DataSource dataSource = DataSourceBuilder.create()
                    .url(url)
                    .username(username)
                    .password(password)
                    .driverClassName("net.snowflake.client.jdbc.SnowflakeDriver")
                    .build();
            
            // Execute query
            try (Connection conn = dataSource.getConnection()) {
                System.out.println("✅ STG Direct connection successful");
                
                // Switch to the correct database and schema
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("USE DATABASE ACDP_CONFIG_DB");
                    stmt.execute("USE SCHEMA CNFG");
                    System.out.println("✅ Switched to ACDP_CONFIG_DB.CNFG");
                }
                
                // Execute the site codes query
                try (PreparedStatement stmt = conn.prepareStatement(query)) {
                    System.out.println("📝 Executing STG site codes query: " + query);
                    
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            String siteCode = rs.getString(1);
                            if (siteCode != null && !siteCode.trim().isEmpty()) {
                                siteCodes.add(siteCode.trim());
                                System.out.println("   Found STG site code: " + siteCode);
                            }
                        }
                    }
                }
            }
            
        } catch (Exception e) {
            System.err.println("❌ STG Direct connection failed: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("STG direct connection failed: " + e.getMessage());
        }
        
        return siteCodes;
    }

    /**
     * Request DTO for site code queries
     */
    public static class SiteCodeRequest {
        private String tenantId;
        private String query;

        public String getTenantId() { return tenantId; }
        public void setTenantId(String tenantId) { this.tenantId = tenantId; }

        public String getQuery() { return query; }
        public void setQuery(String query) { this.query = query; }
    }
}
