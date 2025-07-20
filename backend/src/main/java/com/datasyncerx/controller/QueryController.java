package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import com.datasyncerx.service.QueryExecutionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Query Controller
 * Provides REST endpoints for executing predefined queries across environments
 */
@RestController
@RequestMapping("/api/query")
@CrossOrigin(origins = "*")
public class QueryController {
    
    @Autowired
    private QueryExecutionService queryExecutionService;
    
    /**
     * Execute a query by key for specific environment
     * GET /api/query/execute/{queryKey}/{environment}
     */
    @GetMapping("/execute/{queryKey}/{environment}")
    public ResponseEntity<ApiResponse<QueryExecutionService.QueryExecutionResult>> executeQuery(
            @PathVariable String queryKey, 
            @PathVariable String environment) {
        
        try {
            QueryExecutionService.QueryExecutionResult result = 
                queryExecutionService.executeQuery(queryKey, environment);
            
            ApiResponse<QueryExecutionService.QueryExecutionResult> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(result.isSuccess());
            apiResponse.setData(result);
            apiResponse.setMessage(result.isSuccess() ? 
                "Query '" + queryKey + "' executed successfully on " + environment :
                "Query '" + queryKey + "' failed on " + environment + ": " + result.getErrorMessage());
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            ApiResponse<QueryExecutionService.QueryExecutionResult> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to execute query '" + queryKey + "' on " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }
    
    /**
     * Execute show_databases query for specific environment
     * GET /api/query/databases/{environment}
     */
    @GetMapping("/databases/{environment}")
    public ResponseEntity<ApiResponse<List<String>>> showDatabases(@PathVariable String environment) {
        try {
            List<String> databases = queryExecutionService.showDatabases(environment);
            
            ApiResponse<List<String>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(true);
            apiResponse.setData(databases);
            apiResponse.setMessage("Retrieved " + databases.size() + " database(s) from " + environment);
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            ApiResponse<List<String>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to retrieve databases from " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }
    
    /**
     * Get all available queries
     * GET /api/query/available
     */
    @GetMapping("/available")
    public ResponseEntity<ApiResponse<Map<String, String>>> getAvailableQueries() {
        try {
            Map<String, String> queries = queryExecutionService.getAvailableQueries();
            
            ApiResponse<Map<String, String>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(true);
            apiResponse.setData(queries);
            apiResponse.setMessage("Retrieved " + queries.size() + " available queries");
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            ApiResponse<Map<String, String>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to retrieve available queries: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }
    
    /**
     * Execute current_version query for specific environment
     * GET /api/query/version/{environment}
     */
    @GetMapping("/version/{environment}")
    public ResponseEntity<ApiResponse<String>> getSnowflakeVersion(@PathVariable String environment) {
        try {
            QueryExecutionService.QueryExecutionResult result = 
                queryExecutionService.executeQuery("current_version", environment);
            
            String version = "";
            if (result.isSuccess() && result.getRows() != null && !result.getRows().isEmpty()) {
                List<Object> firstRow = result.getRows().get(0);
                if (!firstRow.isEmpty() && firstRow.get(0) != null) {
                    version = firstRow.get(0).toString();
                }
            }
            
            ApiResponse<String> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(result.isSuccess());
            apiResponse.setData(version);
            apiResponse.setMessage(result.isSuccess() ? 
                "Retrieved Snowflake version from " + environment :
                "Failed to get version from " + environment + ": " + result.getErrorMessage());
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            ApiResponse<String> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get Snowflake version from " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }
    
    /**
     * Execute current_role query for specific environment
     * GET /api/query/role/{environment}
     */
    @GetMapping("/role/{environment}")
    public ResponseEntity<ApiResponse<String>> getCurrentRole(@PathVariable String environment) {
        try {
            QueryExecutionService.QueryExecutionResult result = 
                queryExecutionService.executeQuery("current_role", environment);
            
            String role = "";
            if (result.isSuccess() && result.getRows() != null && !result.getRows().isEmpty()) {
                List<Object> firstRow = result.getRows().get(0);
                if (!firstRow.isEmpty() && firstRow.get(0) != null) {
                    role = firstRow.get(0).toString();
                }
            }
            
            ApiResponse<String> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(result.isSuccess());
            apiResponse.setData(role);
            apiResponse.setMessage(result.isSuccess() ? 
                "Retrieved current role from " + environment :
                "Failed to get role from " + environment + ": " + result.getErrorMessage());
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            ApiResponse<String> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get current role from " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }
    
    /**
     * Execute current_schema query for specific environment
     * GET /api/query/schema/{environment}
     */
    @GetMapping("/schema/{environment}")
    public ResponseEntity<ApiResponse<String>> getCurrentSchema(@PathVariable String environment) {
        try {
            QueryExecutionService.QueryExecutionResult result = 
                queryExecutionService.executeQuery("current_schema", environment);
            
            String schema = "";
            if (result.isSuccess() && result.getRows() != null && !result.getRows().isEmpty()) {
                List<Object> firstRow = result.getRows().get(0);
                if (!firstRow.isEmpty() && firstRow.get(0) != null) {
                    schema = firstRow.get(0).toString();
                }
            }
            
            ApiResponse<String> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(result.isSuccess());
            apiResponse.setData(schema);
            apiResponse.setMessage(result.isSuccess() ? 
                "Retrieved current schema from " + environment :
                "Failed to get schema from " + environment + ": " + result.getErrorMessage());
            
            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            ApiResponse<String> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get current schema from " + environment + ": " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }
}
