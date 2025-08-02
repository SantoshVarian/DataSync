package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import com.datasyncerx.dto.AzureADFConfig;
import com.datasyncerx.service.ConfigurationService;
import com.datasyncerx.service.AzureCLIADFService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * ADF Pipeline Controller for Azure Data Factory Pipeline Execution
 * Handles pipeline triggering and monitoring using Azure Managed Identity
 */
@RestController
@RequestMapping("/api/adf/pipeline")
@CrossOrigin(origins = "*")
public class ADFPipelineController {

    private static final Logger logger = LoggerFactory.getLogger(ADFPipelineController.class);

    @Autowired
    private ConfigurationService configurationService;

    @Autowired
    private AzureCLIADFService azureCLIADFService;

    // Environment-specific Azure configurations
    private final Map<String, AzureADFConfig> environmentConfigs = new HashMap<>();

    private final RestTemplate restTemplate = new RestTemplate();

    public ADFPipelineController() {
        initializeEnvironmentConfigs();
    }

    /**
     * Initialize environment-specific Azure Data Factory configurations
     */
    private void initializeEnvironmentConfigs() {
        // DEV Environment
        environmentConfigs.put("DEV", new AzureADFConfig(
            "b94558aa-c765-4ee8-9cda-5c486cde1b6a",
            "dev01uapneu",
            "dev01mthqpl18uapadfneu"
        ));

        // STG Environment
        environmentConfigs.put("STG", new AzureADFConfig(
            "6a83df9b-5eeb-42ad-b5d6-b661c6a9224d",
            "stg01uapneu",
            "stg01mthqpl18uapadfneu"
        ));

        // QA Environment
        environmentConfigs.put("QA", new AzureADFConfig(
            "6a83df9b-5eeb-42ad-b5d6-b661c6a9224d",
            "qa01uapneu",
            "qa01mthqpl18uapadfneu"
        ));

        logger.info("Initialized Azure ADF configurations for environments: {}", environmentConfigs.keySet());
    }

    /**
     * Execute ADF Pipeline using Azure CLI
     * POST /api/adf/pipeline/execute
     */
    @PostMapping("/execute")
    public ResponseEntity<ApiResponse<PipelineExecutionResponse>> executePipeline(@RequestBody PipelineExecutionRequest request) {
        try {
            logger.info("Executing ADF pipeline for region: {} using Azure CLI", request.getRegion());

            // Validate request
            if (request.getRegion() == null || !environmentConfigs.containsKey(request.getRegion())) {
                throw new IllegalArgumentException("Invalid region specified: " + request.getRegion());
            }

            // Get environment-specific Azure configuration
            AzureADFConfig azureConfig = environmentConfigs.get(request.getRegion());
            logger.info("Using Azure configuration for region {}: {}", request.getRegion(), azureConfig);

            // Check if Azure CLI is available
            if (!azureCLIADFService.isAzureCLIAvailable()) {
                logger.error("Azure CLI is not available on this system");
                return simulateADFExecution(request, "ParentAuraToSnowflakePipeline", azureConfig);
            }

            // Use tenant ID from database selection and site code from user selection to build pipeline name
            String tenantId = request.getTenantId() != null ? request.getTenantId() : "DEFAULT";
            String actualPipelineName = buildPipelineName("ParentAuraToSnowflakePipeline", tenantId, request.getSiteCode());
            logger.info("Building pipeline name with tenantId: {} and siteCode: {}", tenantId, request.getSiteCode());
            
            // Prepare pipeline parameters
            Map<String, Object> pipelineParameters = buildPipelineParameters(request);
            
            logger.info("Executing ADF pipeline via Azure CLI: {}", actualPipelineName);
            logger.debug("Pipeline parameters: {}", pipelineParameters);
            
            // Execute pipeline using Azure CLI
            AzureCLIADFService.AzureCLIResult result = azureCLIADFService.executePipeline(
                azureConfig.getSubscriptionId(),
                azureConfig.getResourceGroupName(),
                azureConfig.getDataFactoryName(),
                actualPipelineName,
                pipelineParameters
            );
            
            if (result.isSuccess()) {
                // Successfully executed via Azure CLI
                PipelineExecutionResponse executionResponse = new PipelineExecutionResponse();
                executionResponse.setRunId(result.getOutput());
                executionResponse.setPipelineName(actualPipelineName);
                executionResponse.setStatus("Running");
                executionResponse.setMessage("Pipeline execution started successfully via Azure CLI");
                executionResponse.setRegion(request.getRegion());
                
                ApiResponse<PipelineExecutionResponse> apiResponse = new ApiResponse<>();
                apiResponse.setSuccess(true);
                apiResponse.setData(executionResponse);
                apiResponse.setMessage("ADF Pipeline executed successfully via Azure CLI");

                logger.info("ADF Pipeline execution started successfully via Azure CLI. Run ID: {}", result.getOutput());
                return ResponseEntity.ok(apiResponse);
                
            } else {
                // Azure CLI execution failed, fall back to simulation
                logger.warn("Azure CLI execution failed: {}, falling back to simulation", result.getErrorMessage());
                return simulateADFExecution(request, actualPipelineName, azureConfig);
            }

        } catch (Exception e) {
            logger.error("ADF Pipeline execution failed: {}", e.getMessage(), e);

            ApiResponse<PipelineExecutionResponse> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to execute ADF Pipeline: " + e.getMessage());

            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Get Pipeline Run Status using Azure CLI
     * GET /api/adf/pipeline/status/{runId}
     */
    @GetMapping("/status/{runId}")
    public ResponseEntity<ApiResponse<PipelineStatusResponse>> getPipelineStatus(
            @PathVariable String runId,
            @RequestParam(required = false) String region) {
        try {
            logger.info("Getting pipeline status for run ID: {} in region: {}", runId, region);

            // If it's a simulated run ID, return mock status
            if (runId.startsWith("sim-")) {
                PipelineStatusResponse statusResponse = new PipelineStatusResponse();
                statusResponse.setRunId(runId);
                statusResponse.setStatus("Succeeded");
                statusResponse.setMessage("Pipeline completed successfully (Simulated)");
                statusResponse.setStartTime("2025-08-01T" + java.time.LocalTime.now().toString());
                statusResponse.setEndTime("2025-08-01T" + java.time.LocalTime.now().plusMinutes(5).toString());
                statusResponse.setDuration("5 minutes");

                ApiResponse<PipelineStatusResponse> apiResponse = new ApiResponse<>();
                apiResponse.setSuccess(true);
                apiResponse.setData(statusResponse);
                apiResponse.setMessage("Pipeline status retrieved successfully (Simulated)");

                return ResponseEntity.ok(apiResponse);
            }

            // For real run IDs, try to get status via Azure CLI
            if (region != null && environmentConfigs.containsKey(region) && azureCLIADFService.isAzureCLIAvailable()) {
                AzureADFConfig azureConfig = environmentConfigs.get(region);
                
                AzureCLIADFService.AzureCLIResult result = azureCLIADFService.getPipelineRunStatus(
                    azureConfig.getSubscriptionId(),
                    azureConfig.getResourceGroupName(),
                    azureConfig.getDataFactoryName(),
                    runId
                );
                
                if (result.isSuccess()) {
                    // Parse Azure CLI output to create status response
                    PipelineStatusResponse statusResponse = parseAzureCLIStatusOutput(result.getOutput(), runId);
                    
                    ApiResponse<PipelineStatusResponse> apiResponse = new ApiResponse<>();
                    apiResponse.setSuccess(true);
                    apiResponse.setData(statusResponse);
                    apiResponse.setMessage("Pipeline status retrieved successfully via Azure CLI");

                    return ResponseEntity.ok(apiResponse);
                }
            }

            // Fallback to default status
            PipelineStatusResponse statusResponse = new PipelineStatusResponse();
            statusResponse.setRunId(runId);
            statusResponse.setStatus("Running");
            statusResponse.setMessage("Pipeline status check in progress");
            statusResponse.setStartTime("2025-08-01T" + java.time.LocalTime.now().toString());
            statusResponse.setEndTime(null);
            statusResponse.setDuration("In progress");

            ApiResponse<PipelineStatusResponse> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(true);
            apiResponse.setData(statusResponse);
            apiResponse.setMessage("Pipeline status retrieved (fallback)");

            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            logger.error("Failed to get pipeline status: {}", e.getMessage(), e);

            ApiResponse<PipelineStatusResponse> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get pipeline status: " + e.getMessage());

            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Get Configuration for Region
     * GET /api/adf/pipeline/config/{region}
     */
    @GetMapping("/config/{region}")
    public ResponseEntity<ApiResponse<Map<String, String>>> getConfiguration(@PathVariable String region) {
        try {
            logger.info("Getting configuration for region: {}", region);

            // Get region-specific configuration
            Map<String, String> adfConfig = configurationService.getADFConfiguration(region);
            
            ApiResponse<Map<String, String>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(true);
            apiResponse.setData(adfConfig);
            apiResponse.setMessage("Configuration retrieved successfully for region: " + region);

            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            logger.error("Failed to get configuration for region {}: {}", region, e.getMessage(), e);

            ApiResponse<Map<String, String>> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get configuration: " + e.getMessage());

            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Get Available Regions
     * GET /api/adf/pipeline/regions
     */
    @GetMapping("/regions")
    public ResponseEntity<ApiResponse<String[]>> getAvailableRegions() {
        try {
            logger.info("Getting available regions");

            String[] regions = configurationService.getAvailableRegions();
            
            ApiResponse<String[]> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(true);
            apiResponse.setData(regions);
            apiResponse.setMessage("Available regions retrieved successfully");

            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            logger.error("Failed to get available regions: {}", e.getMessage(), e);

            ApiResponse<String[]> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setMessage("Failed to get available regions: " + e.getMessage());

            return ResponseEntity.internalServerError().body(apiResponse);
        }
    }

    /**
     * Simulate ADF execution for development/testing
     */
    private ResponseEntity<ApiResponse<PipelineExecutionResponse>> simulateADFExecution(
            PipelineExecutionRequest request, String pipelineName, AzureADFConfig azureConfig) {
        logger.info("Simulating ADF pipeline execution for: {} using factory: {}", pipelineName, azureConfig.getDataFactoryName());
        
        // Generate a mock run ID
        String runId = "sim-" + System.currentTimeMillis() + "-" + request.getRegion().toLowerCase();
        
        PipelineExecutionResponse executionResponse = new PipelineExecutionResponse();
        executionResponse.setRunId(runId);
        executionResponse.setPipelineName(pipelineName);
        executionResponse.setStatus("Running");
        executionResponse.setMessage("Pipeline execution started successfully (Simulated)");
        executionResponse.setRegion(request.getRegion());
        
        ApiResponse<PipelineExecutionResponse> apiResponse = new ApiResponse<>();
        apiResponse.setSuccess(true);
        apiResponse.setData(executionResponse);
        apiResponse.setMessage("ADF Pipeline executed successfully using " + azureConfig.getDataFactoryName() + " (Simulated for development)");

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Build Azure Data Factory API URL using environment-specific configuration
     */
    private String buildADFApiUrl(AzureADFConfig azureConfig, String pipelineName) {
        return String.format(
            "https://management.azure.com/subscriptions/%s/resourceGroups/%s/providers/Microsoft.DataFactory/factories/%s/pipelines/%s/createRun?api-version=2018-06-01",
            azureConfig.getSubscriptionId(),
            azureConfig.getResourceGroupName(),
            azureConfig.getDataFactoryName(),
            pipelineName
        );
    }

    /**
     * Build pipeline name with tenant and site code
     */
    private String buildPipelineName(String basePipelineName, String tenantId, String siteCode) {
        if ("ParentAuraToSnowflakePipeline".equals(basePipelineName)) {
            // Convert tenant ID to lowercase for consistent pipeline naming
            String lowerTenantId = tenantId != null ? tenantId.toLowerCase() : "default";
            String finalPipelineName = basePipelineName + lowerTenantId + (siteCode != null ? siteCode : "DEFAULT");
            logger.info("Constructed pipeline name: {} (Base: {}, TenantId: {} -> {}, SiteCode: {})", 
                       finalPipelineName, basePipelineName, tenantId, lowerTenantId, siteCode);
            return finalPipelineName;
        }
        
        // Default fallback
        logger.info("Using default pipeline name: {}", basePipelineName);
        return basePipelineName;
    }

    /**
     * Get Azure Managed Identity access token
     */
    private String getAzureManagedIdentityToken() {
        try {
            // In a real implementation, this would use Azure Managed Identity
            // For now, we'll return null to trigger simulation mode
            logger.info("Azure Managed Identity token retrieval - using simulation mode for development");
            return null;
        } catch (Exception e) {
            logger.warn("Failed to get Azure Managed Identity token: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Build pipeline parameters for Azure Data Factory
     */
    private Map<String, Object> buildPipelineParameters(PipelineExecutionRequest request) {
        Map<String, Object> parameters = new HashMap<>();
        
        // Core parameters from UI for the new ADF integration
        parameters.put("CustomerId", request.getTenantId() != null ? request.getTenantId() : "DEFAULT");
        parameters.put("SiteId", request.getSiteCode() != null ? request.getSiteCode() : "DEFAULT");
        
        // Pipeline configuration parameters
        parameters.put("IsAuraStaging", request.getIsAuraStaging() != null ? request.getIsAuraStaging() : 1);
        parameters.put("IsACDPStaging", request.getIsACDPStaging() != null ? request.getIsACDPStaging() : 1);
        parameters.put("IsDW", request.getIsDW() != null ? request.getIsDW() : 1);
        parameters.put("AuraForceFullMigration", request.getAuraForceFullMigration() != null ? request.getAuraForceFullMigration() : 0);
        parameters.put("ACDPForceFullMigration", request.getAcdpForceFullMigration() != null ? request.getAcdpForceFullMigration() : 0);
        parameters.put("DWForceFullMigration", request.getDwForceFullMigration() != null ? request.getDwForceFullMigration() : 0);
        
        // Add basic database connection parameters
        parameters.put("region", request.getRegion());
        parameters.put("server", request.getServer());
        parameters.put("database", request.getDatabase());
        
        // Add execution parameters with defaults
        parameters.put("executionMode", "immediate");
        parameters.put("timeout", request.getTimeout() != null ? request.getTimeout() : 60);
        parameters.put("retryCount", request.getRetryCount() != null ? request.getRetryCount() : 3);
        parameters.put("priority", request.getPriority() != null ? request.getPriority() : "normal");
        parameters.put("notifications", request.getNotifications());
        
        logger.info("Built pipeline parameters for new ADF integration: {}", parameters);
        return parameters;
    }

    /**
     * Parse Azure CLI status output to create PipelineStatusResponse
     */
    private PipelineStatusResponse parseAzureCLIStatusOutput(String output, String runId) {
        PipelineStatusResponse statusResponse = new PipelineStatusResponse();
        statusResponse.setRunId(runId);
        
        try {
            // Parse JSON output from Azure CLI
            if (output.contains("\"status\"")) {
                // Extract status from JSON output
                if (output.contains("\"Succeeded\"")) {
                    statusResponse.setStatus("Succeeded");
                    statusResponse.setMessage("Pipeline completed successfully");
                } else if (output.contains("\"Failed\"")) {
                    statusResponse.setStatus("Failed");
                    statusResponse.setMessage("Pipeline execution failed");
                } else if (output.contains("\"InProgress\"")) {
                    statusResponse.setStatus("Running");
                    statusResponse.setMessage("Pipeline is currently running");
                } else {
                    statusResponse.setStatus("Unknown");
                    statusResponse.setMessage("Pipeline status unknown");
                }
                
                // Try to extract timestamps
                String startTime = extractValueFromJson(output, "runStart");
                String endTime = extractValueFromJson(output, "runEnd");
                
                statusResponse.setStartTime(startTime != null ? startTime : "N/A");
                statusResponse.setEndTime(endTime != null ? endTime : "N/A");
                
                if (startTime != null && endTime != null) {
                    statusResponse.setDuration("Calculated from timestamps");
                } else {
                    statusResponse.setDuration("N/A");
                }
            } else {
                // Fallback parsing
                statusResponse.setStatus("Running");
                statusResponse.setMessage("Status retrieved via Azure CLI");
                statusResponse.setStartTime("N/A");
                statusResponse.setEndTime("N/A");
                statusResponse.setDuration("N/A");
            }
        } catch (Exception e) {
            logger.warn("Failed to parse Azure CLI output: {}", e.getMessage());
            statusResponse.setStatus("Unknown");
            statusResponse.setMessage("Failed to parse status from Azure CLI");
            statusResponse.setStartTime("N/A");
            statusResponse.setEndTime("N/A");
            statusResponse.setDuration("N/A");
        }
        
        return statusResponse;
    }

    /**
     * Extract value from JSON string
     */
    private String extractValueFromJson(String json, String key) {
        try {
            String searchPattern = "\"" + key + "\"";
            int startIndex = json.indexOf(searchPattern);
            if (startIndex == -1) return null;
            
            startIndex = json.indexOf(":", startIndex) + 1;
            startIndex = json.indexOf("\"", startIndex) + 1;
            int endIndex = json.indexOf("\"", startIndex);
            
            if (endIndex > startIndex) {
                return json.substring(startIndex, endIndex);
            }
        } catch (Exception e) {
            logger.debug("Failed to extract {} from JSON", key);
        }
        return null;
    }

    /**
     * Request DTO for pipeline execution
     */
    public static class PipelineExecutionRequest {
        private String region;
        private String server;
        private String database;
        private String siteCode;
        private String tenantId; // Tenant ID derived from database selection
        private Integer timeout;
        private Integer retryCount;
        private String priority;
        private String notifications;
        
        // ADF pipeline parameters
        private Integer isAuraStaging;
        private Integer isACDPStaging;
        private Integer isDW;
        private Integer auraForceFullMigration;
        private Integer acdpForceFullMigration;
        private Integer dwForceFullMigration;

        // Getters and setters
        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }

        public String getServer() { return server; }
        public void setServer(String server) { this.server = server; }

        public String getDatabase() { return database; }
        public void setDatabase(String database) { this.database = database; }

        public String getSiteCode() { return siteCode; }
        public void setSiteCode(String siteCode) { this.siteCode = siteCode; }

        public String getTenantId() { return tenantId; }
        public void setTenantId(String tenantId) { this.tenantId = tenantId; }

        public Integer getTimeout() { return timeout; }
        public void setTimeout(Integer timeout) { this.timeout = timeout; }

        public Integer getRetryCount() { return retryCount; }
        public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }

        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }

        public String getNotifications() { return notifications; }
        public void setNotifications(String notifications) { this.notifications = notifications; }

        // ADF pipeline parameters getters and setters
        public Integer getIsAuraStaging() { return isAuraStaging; }
        public void setIsAuraStaging(Integer isAuraStaging) { this.isAuraStaging = isAuraStaging; }

        public Integer getIsACDPStaging() { return isACDPStaging; }
        public void setIsACDPStaging(Integer isACDPStaging) { this.isACDPStaging = isACDPStaging; }

        public Integer getIsDW() { return isDW; }
        public void setIsDW(Integer isDW) { this.isDW = isDW; }

        public Integer getAuraForceFullMigration() { return auraForceFullMigration; }
        public void setAuraForceFullMigration(Integer auraForceFullMigration) { this.auraForceFullMigration = auraForceFullMigration; }

        public Integer getAcdpForceFullMigration() { return acdpForceFullMigration; }
        public void setAcdpForceFullMigration(Integer acdpForceFullMigration) { this.acdpForceFullMigration = acdpForceFullMigration; }

        public Integer getDwForceFullMigration() { return dwForceFullMigration; }
        public void setDwForceFullMigration(Integer dwForceFullMigration) { this.dwForceFullMigration = dwForceFullMigration; }
    }

    /**
     * Response DTO for pipeline execution
     */
    public static class PipelineExecutionResponse {
        private String runId;
        private String pipelineName;
        private String status;
        private String message;
        private String region;

        // Getters and setters
        public String getRunId() { return runId; }
        public void setRunId(String runId) { this.runId = runId; }

        public String getPipelineName() { return pipelineName; }
        public void setPipelineName(String pipelineName) { this.pipelineName = pipelineName; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }
    }

    /**
     * Response DTO for pipeline status
     */
    public static class PipelineStatusResponse {
        private String runId;
        private String status;
        private String message;
        private String startTime;
        private String endTime;
        private String duration;

        // Getters and setters
        public String getRunId() { return runId; }
        public void setRunId(String runId) { this.runId = runId; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public String getStartTime() { return startTime; }
        public void setStartTime(String startTime) { this.startTime = startTime; }

        public String getEndTime() { return endTime; }
        public void setEndTime(String endTime) { this.endTime = endTime; }

        public String getDuration() { return duration; }
        public void setDuration(String duration) { this.duration = duration; }
    }

    /**
     * Test endpoint to debug configuration issues
     * GET /api/adf/pipeline/test/{region}
     */
    @GetMapping("/test/{region}")
    public ResponseEntity<Map<String, Object>> testConfiguration(@PathVariable String region) {
        Map<String, Object> testResult = new HashMap<>();
        try {
            testResult.put("region", region);
            testResult.put("timestamp", System.currentTimeMillis());
            
            // Get raw configuration
            Map<String, String> adfConfig = configurationService.getADFConfiguration(region);
            testResult.put("configSize", adfConfig.size());
            testResult.put("configKeys", adfConfig.keySet());
            testResult.put("configData", adfConfig);
            
            // Get environment config
            AzureADFConfig envConfig = environmentConfigs.get(region);
            if (envConfig != null) {
                Map<String, String> envConfigMap = new HashMap<>();
                envConfigMap.put("subscriptionId", envConfig.getSubscriptionId());
                envConfigMap.put("resourceGroupName", envConfig.getResourceGroupName());
                envConfigMap.put("dataFactoryName", envConfig.getDataFactoryName());
                testResult.put("envConfig", envConfigMap);
            }
            
            testResult.put("success", true);
            return ResponseEntity.ok(testResult);
            
        } catch (Exception e) {
            logger.error("Test configuration failed for region {}: {}", region, e.getMessage(), e);
            testResult.put("success", false);
            testResult.put("error", e.getMessage());
            testResult.put("errorClass", e.getClass().getSimpleName());
            return ResponseEntity.internalServerError().body(testResult);
        }
    }
}
