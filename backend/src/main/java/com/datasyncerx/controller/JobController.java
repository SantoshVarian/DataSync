package com.datasyncerx.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
public class JobController {

    // Trigger job
    @PostMapping("/job/trigger")
    public ResponseEntity<Map<String, Object>> triggerJob(@RequestBody Map<String, Object> request) {
        try {
            String connectionId = (String) request.get("connectionId");
            String jobType = (String) request.get("jobType");
            Map<String, Object> jobConfig = (Map<String, Object>) request.get("jobConfig");
            
            // Validate required fields
            if (connectionId == null || jobType == null) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("error", "Missing required fields: connectionId, jobType");
                return ResponseEntity.badRequest().body(response);
            }

            // Generate job ID
            String jobId = "job_" + System.currentTimeMillis() + "_" + 
                          java.util.UUID.randomUUID().toString().substring(0, 8);
            
            // Based on job type, execute appropriate logic
            Map<String, Object> result = new HashMap<>();
            switch (jobType.toLowerCase()) {
                case "adf":
                    result = handleADFJob(connectionId, jobId, jobConfig);
                    break;
                case "etl":
                    result = handleETLJob(connectionId, jobId, jobConfig);
                    break;
                case "powerbi":
                    result = handlePowerBIJob(connectionId, jobId, jobConfig);
                    break;
                default:
                    Map<String, Object> response = new HashMap<>();
                    response.put("success", false);
                    response.put("error", "Unsupported job type: " + jobType);
                    return ResponseEntity.badRequest().body(response);
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("jobId", jobId);
            response.put("data", result);
            return ResponseEntity.ok(response);
            
        } catch (Exception error) {
            System.err.println("Job trigger error: " + error.getMessage());
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", error.getMessage() != null ? error.getMessage() : "Job trigger failed");
            return ResponseEntity.status(500).body(response);
        }
    }

    // Get job status
    @GetMapping("/job/status/{jobId}")
    public ResponseEntity<Map<String, Object>> getJobStatus(@PathVariable String jobId) {
        try {
            // This is a placeholder - in a real implementation, you would track job status
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("jobId", jobId);
            response.put("status", "running");
            response.put("progress", 75);
            response.put("message", "Job is running successfully");
            response.put("startTime", new java.util.Date().toString());
            
            // Mock task list
            java.util.List<Map<String, Object>> tasks = new java.util.ArrayList<>();
            
            Map<String, Object> task1 = new HashMap<>();
            task1.put("name", "Data Extraction");
            task1.put("status", "completed");
            task1.put("progress", 100);
            tasks.add(task1);
            
            Map<String, Object> task2 = new HashMap<>();
            task2.put("name", "Data Transformation");
            task2.put("status", "running");
            task2.put("progress", 60);
            tasks.add(task2);
            
            Map<String, Object> task3 = new HashMap<>();
            task3.put("name", "Data Loading");
            task3.put("status", "pending");
            task3.put("progress", 0);
            tasks.add(task3);
            
            response.put("tasks", tasks);
            return ResponseEntity.ok(response);
            
        } catch (Exception error) {
            System.err.println("Get job status error: " + error.getMessage());
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", error.getMessage() != null ? error.getMessage() : "Internal server error");
            return ResponseEntity.status(500).body(response);
        }
    }

    // Handle ADF job
    private Map<String, Object> handleADFJob(String connectionId, String jobId, Map<String, Object> jobConfig) {
        Map<String, Object> result = new HashMap<>();
        result.put("type", "ADF");
        result.put("message", "ADF pipeline triggered successfully");
        result.put("pipelineStatus", "Running");
        result.put("connectionId", connectionId);
        result.put("jobId", jobId);
        
        if (jobConfig != null) {
            result.put("pipelineName", jobConfig.getOrDefault("pipelineName", "Default_Pipeline"));
            result.put("triggeredBy", jobConfig.getOrDefault("triggeredBy", "System"));
        }
        
        return result;
    }

    // Handle ETL job
    private Map<String, Object> handleETLJob(String connectionId, String jobId, Map<String, Object> jobConfig) {
        Map<String, Object> result = new HashMap<>();
        result.put("type", "ETL");
        result.put("message", "ETL job started successfully");
        result.put("jobStatus", "Running");
        result.put("connectionId", connectionId);
        result.put("jobId", jobId);
        
        if (jobConfig != null) {
            result.put("jobName", jobConfig.getOrDefault("jobName", "Default_ETL_Job"));
            result.put("triggeredBy", jobConfig.getOrDefault("triggeredBy", "System"));
        }
        
        return result;
    }

    // Handle PowerBI job
    private Map<String, Object> handlePowerBIJob(String connectionId, String jobId, Map<String, Object> jobConfig) {
        Map<String, Object> result = new HashMap<>();
        result.put("type", "PowerBI");
        result.put("message", "PowerBI refresh triggered successfully");
        result.put("datasetStatus", "Refreshing");
        result.put("connectionId", connectionId);
        result.put("jobId", jobId);
        
        if (jobConfig != null) {
            result.put("datasetId", jobConfig.getOrDefault("datasetId", "default_dataset"));
            result.put("datasetName", jobConfig.getOrDefault("datasetName", "Default Dataset"));
            result.put("triggeredBy", jobConfig.getOrDefault("triggeredBy", "System"));
        }
        
        return result;
    }
}
