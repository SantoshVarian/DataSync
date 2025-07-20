package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import com.datasyncerx.service.DynamicConnectionManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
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

    private static final Logger logger = LoggerFactory.getLogger(ADFController.class);

    @Autowired
    private DynamicConnectionManager dynamicConnectionManager;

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
            logger.info("Fetching site codes for tenant: {}", request.getTenantId());

            // Create a temporary connection to ACDP_CONFIG_DB for the query
            String connectionId = createTempConfigConnection();
            
            List<String> siteCodes = new ArrayList<>();
            
            try (Connection conn = dynamicConnectionManager.getConnection(connectionId)) {
                try (PreparedStatement stmt = conn.prepareStatement(request.getQuery())) {
                    stmt.setString(1, request.getTenantId());
                    
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            String siteCode = rs.getString(1);
                            if (siteCode != null && !siteCode.trim().isEmpty()) {
                                siteCodes.add(siteCode.trim());
                            }
                        }
                    }
                }
            } finally {
                // Clean up temporary connection
                dynamicConnectionManager.removeConnection(connectionId);
            }

            ApiResponse<List<String>> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(siteCodes);
            response.setMessage("Site codes fetched successfully");

            logger.info("Found {} site codes for tenant: {}", siteCodes.size(), request.getTenantId());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Site code fetch failed for tenant {}: {}", request.getTenantId(), e.getMessage());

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
        private String query;

        public String getTenantId() { return tenantId; }
        public void setTenantId(String tenantId) { this.tenantId = tenantId; }

        public String getQuery() { return query; }
        public void setQuery(String query) { this.query = query; }
    }
}
