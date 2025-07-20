package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import com.datasyncerx.dto.CreateConnectionRequest;
import com.datasyncerx.service.DynamicConnectionManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * ETL Controller for Dynamic Connection Management
 * Handles DV-ETL operations with dynamic Snowflake connections
 */
@RestController
@RequestMapping("/api/etl")
@CrossOrigin(origins = "*")
public class ETLController {

    @Autowired
    private DynamicConnectionManager dynamicConnectionManager;

    /**
     * Create dynamic connection based on UI selections
     * POST /api/etl/connection
     */
    @PostMapping("/connection")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createDynamicConnection(@RequestBody CreateConnectionRequest request) {
        try {
            System.out.println("📋 Creating dynamic connection for DV-ETL");
            System.out.println("   Full Request Object: " + request);
            System.out.println("   Request.getRegion(): " + request.getRegion());
            System.out.println("   Request.getEnvironment(): " + request.getEnvironment());
            System.out.println("   Request.getDatabase(): " + request.getDatabase());
            System.out.println("   Request.getUsername(): " + request.getUsername());

            String connectionId;
            
            if (request.getPassword() != null && !request.getPassword().isEmpty()) {
                // Full connection creation with all parameters
                connectionId = dynamicConnectionManager.createDynamicConnection(
                    request.getRegion(),
                    request.getServerUrl(),
                    request.getDatabase(),
                    request.getUsername(),
                    request.getPassword(),
                    request.getWarehouse() != null ? request.getWarehouse() : "ETL_WH",
                    request.getSchema() != null ? request.getSchema() : "CNFG"
                );
            } else {
                // Simplified connection creation from UI (auto-populate password)
                connectionId = dynamicConnectionManager.createConnectionFromUI(
                    request.getRegion(),
                    request.getDatabase(),
                    request.getUsername()
                );
            }

            DynamicConnectionManager.ConnectionInfo connectionInfo = 
                dynamicConnectionManager.getConnectionInfo(connectionId);

            Map<String, Object> responseData = new HashMap<>();
            responseData.put("connectionId", connectionId);
            responseData.put("region", connectionInfo.getRegion());
            responseData.put("database", connectionInfo.getDatabase());
            responseData.put("warehouse", connectionInfo.getWarehouse());
            responseData.put("schema", connectionInfo.getSchema());
            responseData.put("isActive", connectionInfo.isActive());
            responseData.put("createdAt", connectionInfo.getCreatedAt());

            ApiResponse<Map<String, Object>> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(responseData);
            response.setMessage("Dynamic connection created successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("❌ Error creating dynamic connection: " + e.getMessage());
            e.printStackTrace();
            System.err.println("❌ Exception class: " + e.getClass().getName());
            System.err.println("❌ Stack trace:");
            for (StackTraceElement element : e.getStackTrace()) {
                System.err.println("   " + element.toString());
            }

            ApiResponse<Map<String, Object>> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to create dynamic connection: " + e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Update existing connection
     * PUT /api/etl/connection/{connectionId}
     */
    @PutMapping("/connection/{connectionId}")
    public ResponseEntity<ApiResponse<String>> updateConnection(@PathVariable String connectionId, 
                                                               @RequestBody CreateConnectionRequest request) {
        try {
            String newConnectionId = dynamicConnectionManager.updateConnection(
                connectionId,
                request.getRegion(),
                request.getServerUrl(),
                request.getDatabase(),
                request.getUsername(),
                request.getPassword(),
                request.getWarehouse() != null ? request.getWarehouse() : "ETL_WH",
                request.getSchema() != null ? request.getSchema() : "CNFG"
            );

            ApiResponse<String> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(newConnectionId);
            response.setMessage("Connection updated successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            ApiResponse<String> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to update connection: " + e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Test dynamic connection
     * GET /api/etl/connection/{connectionId}/test
     */
    @GetMapping("/connection/{connectionId}/test")
    public ResponseEntity<ApiResponse<Boolean>> testConnection(@PathVariable String connectionId) {
        try {
            boolean isValid = dynamicConnectionManager.testConnection(connectionId);

            ApiResponse<Boolean> response = new ApiResponse<>();
            response.setSuccess(isValid);
            response.setData(isValid);
            response.setMessage(isValid ? "Connection test successful" : "Connection test failed");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            ApiResponse<Boolean> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setData(false);
            response.setMessage("Connection test error: " + e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Execute ETL operation
     * POST /api/etl/execute/{connectionId}
     */
    @PostMapping("/execute/{connectionId}")
    public ResponseEntity<ApiResponse<String>> executeETL(@PathVariable String connectionId, 
                                                         @RequestBody ETLRequest etlRequest) {
        try {
            System.out.println("🚀 Executing ETL operation for connection: " + connectionId);

            String result = dynamicConnectionManager.executeETL(connectionId, etlRequest.getEtlQuery());

            ApiResponse<String> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(result);
            response.setMessage("ETL operation completed successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("❌ ETL execution failed: " + e.getMessage());

            ApiResponse<String> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("ETL execution failed: " + e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Get all dynamic connections
     * GET /api/etl/connections
     */
    @GetMapping("/connections")
    public ResponseEntity<ApiResponse<Map<String, DynamicConnectionManager.ConnectionInfo>>> getAllConnections() {
        try {
            Map<String, DynamicConnectionManager.ConnectionInfo> connections = 
                dynamicConnectionManager.getAllConnections();

            ApiResponse<Map<String, DynamicConnectionManager.ConnectionInfo>> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(connections);
            response.setMessage("Retrieved all dynamic connections");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            ApiResponse<Map<String, DynamicConnectionManager.ConnectionInfo>> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to retrieve connections: " + e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Remove dynamic connection
     * DELETE /api/etl/connection/{connectionId}
     */
    @DeleteMapping("/connection/{connectionId}")
    public ResponseEntity<ApiResponse<String>> removeConnection(@PathVariable String connectionId) {
        try {
            dynamicConnectionManager.removeConnection(connectionId);

            ApiResponse<String> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setMessage("Connection removed successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            ApiResponse<String> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to remove connection: " + e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Request DTO for ETL operations
     */
    public static class ETLRequest {
        private String etlQuery;
        private String operation;

        public String getEtlQuery() { return etlQuery; }
        public void setEtlQuery(String etlQuery) { this.etlQuery = etlQuery; }

        public String getOperation() { return operation; }
        public void setOperation(String operation) { this.operation = operation; }
    }
}
