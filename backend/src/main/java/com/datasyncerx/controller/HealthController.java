package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> healthData = new HashMap<>();
        healthData.put("status", "healthy");
        healthData.put("timestamp", LocalDateTime.now());
        healthData.put("service", "DataSyncerX Backend");
        healthData.put("version", "1.0.0");
        
        ApiResponse<Map<String, Object>> response = new ApiResponse<>(true, healthData, "Service is healthy");
        return ResponseEntity.ok(response);
    }
}
