package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import com.datasyncerx.dto.ConnectionTestRequest;
import com.datasyncerx.dto.ConnectionTestResponse;
import com.datasyncerx.service.ConnectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Connection Controller - Updated for Dynamic Multi-Environment Support
 * Handles connection testing and diagnostics for all environments
 */
@RestController
@RequestMapping("/api/connection")
@CrossOrigin(origins = "*")
public class ConnectionController {

    @Autowired
    private ConnectionService connectionService;

    @Value("${datasyncerx.env.dev.url:}")
    private String devUrl;
    
    @Value("${datasyncerx.env.qa.url:}")
    private String qaUrl;
    
    @Value("${datasyncerx.env.stg.url:}")
    private String stagingUrl;

    /**
     * Test database connection for any environment
     * POST /api/connection/test
     */
    @PostMapping("/test")
    public ResponseEntity<ApiResponse<ConnectionTestResponse>> testConnection(@RequestBody ConnectionTestRequest request) {
        try {
            ConnectionTestResponse response = connectionService.testConnection(request.getEnvironment());
            
            ApiResponse<ConnectionTestResponse> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(response.isSuccess());
            apiResponse.setData(response);
            apiResponse.setMessage(response.isSuccess() ? 
                "Connection test successful for " + request.getEnvironment() : 
                "Connection test failed for " + request.getEnvironment());
            
            return ResponseEntity.ok(apiResponse);
        } catch (SQLException e) {
            ApiResponse<ConnectionTestResponse> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Connection test failed: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Test connection for specific environment via path parameter
     * GET /api/connection/test/{environment}
     */
    @GetMapping("/test/{environment}")
    public ResponseEntity<ApiResponse<ConnectionTestResponse>> testConnectionByEnvironment(@PathVariable String environment) {
        try {
            ConnectionTestResponse response = connectionService.testConnection(environment);
            
            ApiResponse<ConnectionTestResponse> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(response.isSuccess());
            apiResponse.setData(response);
            apiResponse.setMessage(response.getMessage());
            
            return ResponseEntity.ok(apiResponse);
        } catch (SQLException e) {
            ApiResponse<ConnectionTestResponse> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Connection test failed for " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Get active connections count for specific environment
     * GET /api/connection/active/{environment}
     */
    @GetMapping("/active/{environment}")
    public ResponseEntity<ApiResponse<Integer>> getActiveConnections(@PathVariable String environment) {
        try {
            Integer activeConnections = connectionService.getActiveConnections(environment);
            
            ApiResponse<Integer> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(true);
            apiResponse.setData(activeConnections);
            apiResponse.setMessage("Retrieved active connections count for " + environment);
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            ApiResponse<Integer> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get active connections for " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Diagnose connection issues for specific environment
     * GET /api/connection/diagnose/{environment}
     */
    @GetMapping("/diagnose/{environment}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> diagnoseConnection(@PathVariable String environment) {
        try {
            Map<String, Object> diagnostics = connectionService.diagnoseConnection(environment);
            
            ApiResponse<Map<String, Object>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess((Boolean) diagnostics.getOrDefault("overallStatus", false));
            apiResponse.setData(diagnostics);
            apiResponse.setMessage(apiResponse.isSuccess() ? 
                "Connection diagnostics completed successfully for " + environment :
                "Connection diagnostics found issues for " + environment);
            
            return ResponseEntity.ok(apiResponse);
        } catch (SQLException e) {
            ApiResponse<Map<String, Object>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Connection diagnostics failed for " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Get server URL for specific environment
     * GET /api/connection/server-url/{environment}
     */
    @GetMapping("/server-url/{environment}")
    public ResponseEntity<ApiResponse<String>> getServerUrl(@PathVariable String environment) {
        try {
            System.out.println("DEBUG: Getting server URL for environment: " + environment);
            System.out.println("DEBUG: devUrl = " + devUrl);
            System.out.println("DEBUG: qaUrl = " + qaUrl);
            System.out.println("DEBUG: stagingUrl = " + stagingUrl);
            
            String serverUrl = "";
            
            switch (environment.toUpperCase()) {
                case "DEV":
                    serverUrl = extractServerFromUrl(devUrl);
                    break;
                case "QA":
                    serverUrl = extractServerFromUrl(qaUrl);
                    break;
                case "STG":
                case "STAGING":
                    serverUrl = extractServerFromUrl(stagingUrl);
                    break;
                default:
                    ApiResponse<String> errorResponse = new ApiResponse<>();
                    errorResponse.setSuccess(false);
                    errorResponse.setMessage("Unknown environment: " + environment);
                    return ResponseEntity.badRequest().body(errorResponse);
            }
            
            System.out.println("DEBUG: Extracted server URL: " + serverUrl);
            
            if (serverUrl.isEmpty()) {
                ApiResponse<String> errorResponse = new ApiResponse<>();
                errorResponse.setSuccess(false);
                errorResponse.setMessage("Server URL not configured for environment: " + environment);
                return ResponseEntity.internalServerError().body(errorResponse);
            }
            
            ApiResponse<String> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(true);
            apiResponse.setData(serverUrl);
            apiResponse.setMessage("Server URL retrieved for " + environment);
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            System.err.println("ERROR: Exception in getServerUrl: " + e.getMessage());
            e.printStackTrace();
            
            ApiResponse<String> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get server URL for " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Get all server URLs for all environments
     * GET /api/connection/server-urls
     */
    @GetMapping("/server-urls")
    public ResponseEntity<ApiResponse<Map<String, String>>> getAllServerUrls() {
        try {
            Map<String, String> serverUrls = new HashMap<>();
            
            serverUrls.put("DEV", extractServerFromUrl(devUrl));
            serverUrls.put("QA", extractServerFromUrl(qaUrl));
            serverUrls.put("STG", extractServerFromUrl(stagingUrl));
            
            ApiResponse<Map<String, String>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(true);
            apiResponse.setData(serverUrls);
            apiResponse.setMessage("Server URLs retrieved for all environments");
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            ApiResponse<Map<String, String>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get server URLs: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Extract server URL from JDBC URL
     * jdbc:snowflake://server.snowflakecomputing.com -> https://server.snowflakecomputing.com
     */
    private String extractServerFromUrl(String jdbcUrl) {
        if (jdbcUrl == null || jdbcUrl.isEmpty()) {
            return "";
        }
        
        // Remove jdbc:snowflake:// prefix
        String serverPart = jdbcUrl.replaceFirst("^jdbc:snowflake://", "");
        
        // Remove any additional parameters after the server name
        if (serverPart.contains("/")) {
            serverPart = serverPart.substring(0, serverPart.indexOf("/"));
        }
        
        if (serverPart.contains("?")) {
            serverPart = serverPart.substring(0, serverPart.indexOf("?"));
        }
        
        // Add https prefix for frontend usage
        return "https://" + serverPart;
    }
}