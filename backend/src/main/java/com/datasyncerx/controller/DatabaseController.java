package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import com.datasyncerx.service.DatabaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/databases")
@CrossOrigin(origins = "*")
public class DatabaseController {

    @Autowired
    private DatabaseService databaseService;

    /**
     * Get list of databases for the current active environment
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<String>>> getDatabases() {
        try {
            List<String> databases = databaseService.fetchDatabases();
            ApiResponse<List<String>> response = new ApiResponse<>(true, databases, "Databases retrieved successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ApiResponse<List<String>> response = new ApiResponse<>(false, null, "Failed to retrieve databases: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Get list of databases for a specific environment
     */
    @GetMapping("/{environment}")
    public ResponseEntity<ApiResponse<List<String>>> getDatabasesByEnvironment(@PathVariable String environment) {
        try {
            List<String> databases = databaseService.fetchDatabasesByEnvironment(environment);
            ApiResponse<List<String>> response = new ApiResponse<>(true, databases, "Databases retrieved successfully for environment: " + environment);
            response.setSource("fresh"); // Indicate this is fresh data
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ApiResponse<List<String>> response = new ApiResponse<>(false, null, "Failed to retrieve databases for environment " + environment + ": " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Get cached databases for a specific environment
     */
    @GetMapping("/{environment}/cached")
    public ResponseEntity<ApiResponse<List<String>>> getCachedDatabases(@PathVariable String environment) {
        try {
            // For now, we'll return the same data as the regular endpoint
            // In a production system, you might implement actual caching
            List<String> databases = databaseService.fetchDatabasesByEnvironment(environment);
            ApiResponse<List<String>> response = new ApiResponse<>(true, databases, "Cached databases retrieved successfully for environment: " + environment);
            response.setSource("cache"); // Add source field to indicate cache
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ApiResponse<List<String>> response = new ApiResponse<>(false, null, "Failed to retrieve cached databases for environment " + environment + ": " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
