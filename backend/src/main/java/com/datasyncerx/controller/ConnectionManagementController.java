package com.datasyncerx.controller;

import com.datasyncerx.service.ConnectionManagementService;
import com.datasyncerx.config.ConnectionRegistry;
import com.datasyncerx.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

/**
 * Connection Management Controller
 * Provides REST endpoints for managing database connections across environments
 */
@RestController
@RequestMapping("/api/connections")
@CrossOrigin(origins = "*")
public class ConnectionManagementController {
    
    @Autowired
    private ConnectionManagementService connectionManagementService;
    
    /**
     * Get all available connections
     * GET /api/connections
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ConnectionManagementService.ConnectionSummary>>> getAllConnections() {
        try {
            List<ConnectionManagementService.ConnectionSummary> connections = connectionManagementService.getAllConnections();
            
            ApiResponse<List<ConnectionManagementService.ConnectionSummary>> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(connections);
            response.setMessage("Retrieved " + connections.size() + " connection(s) successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ApiResponse<List<ConnectionManagementService.ConnectionSummary>> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to retrieve connections: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    /**
     * Get connection details for a specific environment
     * GET /api/connections/{environment}
     */
    @GetMapping("/{environment}")
    public ResponseEntity<ApiResponse<ConnectionRegistry.ConnectionInfo>> getConnection(@PathVariable String environment) {
        try {
            if (!connectionManagementService.hasConnection(environment)) {
                ApiResponse<ConnectionRegistry.ConnectionInfo> response = new ApiResponse<>();
                response.setSuccess(false);
                response.setMessage("Connection not found for environment: " + environment);
                
                return ResponseEntity.notFound().build();
            }
              ConnectionRegistry.ConnectionInfo connection = connectionManagementService.getConnection(environment);

            ApiResponse<ConnectionRegistry.ConnectionInfo> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(connection);
            response.setMessage("Connection details retrieved for environment: " + environment);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ApiResponse<ConnectionRegistry.ConnectionInfo> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to retrieve connection for " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    /**
     * Test connection status for a specific environment
     * GET /api/connections/{environment}/test
     */
    @GetMapping("/{environment}/test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> testConnection(@PathVariable String environment) {
        try {
            if (!connectionManagementService.hasConnection(environment)) {
                ApiResponse<Map<String, Object>> response = new ApiResponse<>();
                response.setSuccess(false);
                response.setMessage("Connection not found for environment: " + environment);
                
                return ResponseEntity.notFound().build();
            }
            
            String status = connectionManagementService.testConnectionStatus(environment);
            ConnectionRegistry.ConnectionInfo connection = connectionManagementService.getConnection(environment);
            
            Map<String, Object> testResult = new HashMap<>();
            testResult.put("environment", environment);
            testResult.put("status", status);
            testResult.put("connectionName", connection.getName());
            testResult.put("url", connection.getUrl());
            testResult.put("username", connection.getUsername());
            testResult.put("role", connection.getRole());
            testResult.put("schema", connection.getSchema());
            testResult.put("lastUsed", connection.getLastUsed());
            testResult.put("isConnected", status.equals("CONNECTED"));
            
            ApiResponse<Map<String, Object>> response = new ApiResponse<>();
            response.setSuccess(status.equals("CONNECTED"));
            response.setData(testResult);
            response.setMessage(status.equals("CONNECTED") ? 
                "Connection test successful for " + environment : 
                "Connection test failed for " + environment + ": " + status);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ApiResponse<Map<String, Object>> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to test connection for " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    /**
     * Get connection statistics
     * GET /api/connections/stats
     */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getConnectionStats() {
        try {
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalConnections", connectionManagementService.getConnectionCount());
            
            List<ConnectionManagementService.ConnectionSummary> connections = connectionManagementService.getAllConnections();
            long activeConnections = connections.stream()
                .mapToLong(conn -> conn.isActive() ? 1 : 0)
                .sum();
            
            long connectedCount = connections.stream()
                .mapToLong(conn -> "CONNECTED".equals(conn.getStatus()) ? 1 : 0)
                .sum();
            
            stats.put("activeConnections", activeConnections);
            stats.put("connectedCount", connectedCount);
            stats.put("availableEnvironments", connections.stream()
                .map(ConnectionManagementService.ConnectionSummary::getEnvironment)
                .toArray());
            
            ApiResponse<Map<String, Object>> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setData(stats);
            response.setMessage("Connection statistics retrieved successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ApiResponse<Map<String, Object>> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to retrieve connection statistics: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
