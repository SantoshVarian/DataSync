package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import com.datasyncerx.service.DynamicConnectionManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * ADF Controller for Azure Data Factory operations
 * Handles site code queries and ADF-specific functionality
 */
@RestController
@RequestMapping("/api/adf")
@CrossOrigin(origins = "*")
public class ADFController {

    private static final Logger logger = LoggerFactory.getLogger(ADFController.class);

    @Autowired
    private DynamicConnectionManager dynamicConnectionManager;

    @Autowired
    @Qualifier("environmentDataSources")
    private Map<String, DataSource> environmentDataSources;

    @Value("${app.adf.config.server:variananalytics_eng.switzerland-north.azure.snowflakecomputing.com}")
    private String configServerUrl;

    @Value("${app.adf.config.database:ACDP_CONFIG_DB}")
    private String configDatabase;

    @Value("${app.adf.config.username:Datasync}")
    private String configUsername;

    @Value("${app.adf.config.password:}")
    private String configPassword;

    @Value("${app.adf.config.warehouse:ETL_WH}")
    private String configWarehouse;

    @Value("${app.adf.config.schema:CNFG}")
    private String configSchema;

    /**
     * Fetch site codes for a specific tenant from Snowflake
     * POST /api/adf/site-codes
     */
    @PostMapping("/site-codes")
    public ResponseEntity<ApiResponse<List<String>>> fetchSiteCodes(@RequestBody SiteCodeRequest request) {
        try {
            logger.info("Fetching site codes for tenant: {} in region: {}", request.getTenantId(), request.getRegion());

            // Determine which environment data source to use based on the region
            String environmentKey = request.getRegion();
            if (environmentKey == null || environmentKey.trim().isEmpty()) {
                environmentKey = "dev"; // Default to DEV if no region specified
                logger.warn("No region specified in request, defaulting to DEV environment");
            } else {
                environmentKey = environmentKey.toLowerCase(); // Convert to lowercase for consistency
            }
            
            DataSource dataSource = environmentDataSources.get(environmentKey);
            if (dataSource == null) {
                throw new RuntimeException(environmentKey.toUpperCase() + " DataSource not available for ACDP_CONFIG_DB queries");
            }
            
            logger.info("Using {} environment data source for site codes query", environmentKey.toUpperCase());
            
            List<String> siteCodes = new ArrayList<>();
            
            try (Connection conn = dataSource.getConnection()) {
                // Set the warehouse and database context for ACDP_CONFIG_DB queries
                try (PreparedStatement warehouseStmt = conn.prepareStatement("USE WAREHOUSE " + configWarehouse)) {
                    warehouseStmt.execute();
                    logger.debug("Set warehouse to: {}", configWarehouse);
                }
                try (PreparedStatement databaseStmt = conn.prepareStatement("USE DATABASE " + configDatabase)) {
                    databaseStmt.execute();
                    logger.debug("Set database to: {}", configDatabase);
                }
                
                try (PreparedStatement stmt = conn.prepareStatement(request.getQuery())) {
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            String siteCode = rs.getString(1);
                            if (siteCode != null && !siteCode.trim().isEmpty()) {
                                siteCodes.add(siteCode.trim());
                            }
                        }
                    }
                }
            }

            ApiResponse<List<String>> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(siteCodes);
            response.setMessage("Site codes fetched successfully from " + environmentKey.toUpperCase() + " environment");

            logger.info("Found {} site codes for tenant: {} in {} environment", siteCodes.size(), request.getTenantId(), environmentKey.toUpperCase());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Site code fetch failed for tenant {} in region {}: {}", request.getTenantId(), request.getRegion(), e.getMessage());

            ApiResponse<List<String>> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to fetch site codes: " + e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Create temporary connection to ACDP_CONFIG_DB for queries
     */
    private String createTempConfigConnection() {
        try {
            logger.debug("Creating temporary connection to ACDP_CONFIG_DB");
            
            return dynamicConnectionManager.createDynamicConnection(
                "CONFIG", configServerUrl, configDatabase, configUsername, 
                configPassword, configWarehouse, configSchema
            );
            
        } catch (Exception e) {
            logger.error("Failed to create config connection: {}", e.getMessage());
            throw new RuntimeException("Failed to create config connection: " + e.getMessage());
        }
    }

    /**
     * Request DTO for site code queries
     */
    public static class SiteCodeRequest {
        private String tenantId;
        private String region;
        private String query;

        public String getTenantId() { return tenantId; }
        public void setTenantId(String tenantId) { this.tenantId = tenantId; }

        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }

        public String getQuery() { return query; }
        public void setQuery(String query) { this.query = query; }
    }
}
