package com.datasyncerx.controller;

import com.datasyncerx.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * ADF Pipeline Trigger Controller
 * Handles triggering Azure Data Factory pipelines based on UI configuration
 */
@RestController
@RequestMapping("/api/adf")
@CrossOrigin(origins = "*")
public class ADFTriggerController {

    // DEV Environment Configuration
    @Value("${adf.devops.az.subscription.name:b94558aa-c765-4ee8-9cda-5c486cde1b6a}")
    private String devSubscriptionId;
    
    @Value("${adf.azure.resource.group:dev-resource-group}")
    private String devResourceGroup;
    
    @Value("${adf.azure.data.factory.name:dev-data-factory}")
    private String devDataFactoryName;
    
    @Value("${adf.azure.pipeline.name:dev-data-pipeline}")
    private String devPipelineName;
    
    @Value("${adf.devops.az.region.name:North Europe}")
    private String devRegionName;
    
    // Development mode flag
    @Value("${adf.development.mode:true}")
    private boolean developmentMode;
    
    // ACDP Configuration
    @Value("${adf.acdp.tenant:w9987f}")
    private String acdpTenant;
    
    @Value("${adf.acdp.trigger.siteid:site1}")
    private String acdpSiteId;
    
    @Value("${adf.acdp.aria.user:ariav15\\varian}")
    private String acdpAriaUser;
    
    @Value("${adf.acdp.aria.password:V@rian01}")
    private String acdpAriaPassword;
    
    @Value("${adf.acdp.aria.hostname:localhost}")
    private String acdpAriaHostname;
    
    // Core Platform Configuration
    @Value("${adf.acdp.coreplatform.domain:dev-varian.io}")
    private String acdpCorePlatformDomain;
    
    @Value("${adf.acdp.snowflake.dns:variananalytics_eng.switzerland-north.azure}")
    private String acdpSnowflakeDns;
    
    @Value("${adf.acdp.snowflake.consumer.dns:shs-varian_devdatashare_azure_switzerland_north}")
    private String acdpSnowflakeConsumerDns;
    
    @Value("${adf.acdp.snowflake.provider.account.id:VARIANANALYTICS_ENG}")
    private String acdpSnowflakeProviderAccountId;
    
    @Value("${adf.acdp.snowflake.consumer.account.id:PL82976}")
    private String acdpSnowflakeConsumerAccountId;
    
    // DevOps Configuration
    @Value("${adf.devops.stage:dev}")
    private String devopsStage;
    
    @Value("${adf.devops.stage.name:dev (neu)}")
    private String devopsStageName;
    
    @Value("${adf.devops.stage.hostname:team-g-neu.dev-varian.io}")
    private String devopsStageHostname;
    
    @Value("${adf.devops.tenant.id:w9987f}")
    private String devopsTenantId;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Trigger ADF Pipeline from UI Configuration using official Azure Data Factory REST API
     * POST /api/adf/trigger
     */
    @PostMapping("/trigger")
    public ResponseEntity<ApiResponse<ADFExecutionResult>> triggerADFPipeline(@RequestBody ADFTriggerRequest request) {
        try {
            System.out.println("🚀 ADF: Triggering pipeline for region: " + request.getRegion());
            System.out.println("   Database: " + request.getDatabase());
            System.out.println("   Site Code: " + request.getSiteCode());
            System.out.println("   Pipeline: " + request.getPipelineName());

            // Validate request
            ValidationResult validation = validateRequest(request);
            if (!validation.isValid) {
                ApiResponse<ADFExecutionResult> response = new ApiResponse<>();
                response.setSuccess(false);
                response.setMessage("Validation failed: " + validation.message);
                return ResponseEntity.badRequest().body(response);
            }

            // Get region configuration from properties (currently supporting DEV)
            String subscriptionId = devSubscriptionId;
            String resourceGroup = devResourceGroup;
            String dataFactoryName = devDataFactoryName;
            
            // Extract tenant ID from database name (if VMS pattern)
            String tenantId = extractTenantId(request.getDatabase());
            
            // Build official Azure Data Factory API URL (as per Microsoft documentation)
            String adfApiUrl = String.format(
                "https://management.azure.com/subscriptions/%s/resourceGroups/%s/providers/Microsoft.DataFactory/factories/%s/pipelines/%s/createRun?api-version=2018-06-01",
                subscriptionId,
                resourceGroup,
                dataFactoryName,
                request.getPipelineName()
            );
            
            System.out.println("📡 ADF: Official Azure API URL: " + adfApiUrl);

            // Prepare pipeline parameters using configuration values
            Map<String, Object> pipelineParameters = buildPipelineParametersFromConfig(request, tenantId);
            
            // Create request body following Azure API format
            Map<String, Object> requestBody = new HashMap<>();
            if (!pipelineParameters.isEmpty()) {
                requestBody.put("parameters", pipelineParameters);
            }
            
            System.out.println("📋 ADF: Request body: " + requestBody);
            
            // In development mode, simulate the Azure ADF API response
            if (developmentMode) {
                System.out.println("🔧 ADF: Running in DEVELOPMENT MODE - simulating Azure API response");
                
                // Generate a simulated run ID
                String runId = "dev-run-" + System.currentTimeMillis();
                
                // Process simulated successful response
                ADFExecutionResult result = new ADFExecutionResult();
                result.setRunId(runId);
                result.setStatus("TRIGGERED");
                result.setPipelineName(request.getPipelineName());
                result.setRegion(request.getRegion());
                result.setTenantId(tenantId);
                result.setSiteCode(request.getSiteCode());
                result.setTriggeredAt(LocalDateTime.now());
                result.setAdfUrl(adfApiUrl);
                result.setSubscriptionId(subscriptionId);
                result.setResourceGroup(resourceGroup);
                result.setDataFactoryName(dataFactoryName);
                
                System.out.println("✅ ADF: DEV MODE - Pipeline simulation triggered successfully. Run ID: " + runId);
                
                ApiResponse<ADFExecutionResult> response = new ApiResponse<>();
                response.setSuccess(true);
                response.setMessage("ADF Pipeline triggered successfully in DEVELOPMENT MODE");
                response.setData(result);
                
                return ResponseEntity.ok(response);
            }
            
            // Production mode - call actual Azure API
            // Prepare headers with Bearer token for Azure authentication
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + getAzureAccessToken(subscriptionId));
            
            // Create HTTP entity
            HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(requestBody, headers);
            
            // Call official Azure Data Factory API
            @SuppressWarnings("rawtypes")
            ResponseEntity<Map> adfResponse = restTemplate.postForEntity(adfApiUrl, httpEntity, Map.class);
            
            if (adfResponse.getStatusCode().is2xxSuccessful() && adfResponse.getBody() != null) {
                // Extract runId from Azure API response (as per official documentation)
                String runId = (String) adfResponse.getBody().get("runId");
                
                if (runId == null || runId.isEmpty()) {
                    System.err.println("❌ ADF: No runId received from Azure API. Response: " + adfResponse.getBody());
                    ApiResponse<ADFExecutionResult> response = new ApiResponse<>();
                    response.setSuccess(false);
                    response.setMessage("Invalid response from Azure Data Factory - missing runId");
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
                }
                
                // Process successful response
                ADFExecutionResult result = new ADFExecutionResult();
                result.setRunId(runId);
                result.setStatus("TRIGGERED");
                result.setPipelineName(request.getPipelineName());
                result.setRegion(request.getRegion());
                result.setTenantId(tenantId);
                result.setSiteCode(request.getSiteCode());
                result.setTriggeredAt(LocalDateTime.now());
                result.setAdfUrl(adfApiUrl);
                result.setSubscriptionId(subscriptionId);
                result.setResourceGroup(resourceGroup);
                result.setDataFactoryName(dataFactoryName);
                
                System.out.println("✅ ADF: Pipeline triggered successfully. Run ID: " + runId);
                
                ApiResponse<ADFExecutionResult> response = new ApiResponse<>();
                response.setSuccess(true);
                response.setMessage("ADF Pipeline triggered successfully using Azure Data Factory API");
                response.setData(result);
                
                return ResponseEntity.ok(response);
                
            } else {
                System.err.println("❌ ADF: Failed to trigger pipeline. Status: " + adfResponse.getStatusCode() + 
                                 ", Response: " + adfResponse.getBody());
                
                String errorMessage = "Failed to trigger ADF pipeline";
                if (adfResponse.getBody() != null && adfResponse.getBody().containsKey("error")) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> error = (Map<String, Object>) adfResponse.getBody().get("error");
                    if (error.containsKey("message")) {
                        errorMessage += ": " + error.get("message");
                    }
                }
                
                ApiResponse<ADFExecutionResult> response = new ApiResponse<>();
                response.setSuccess(false);
                response.setMessage(errorMessage);
                return ResponseEntity.status(adfResponse.getStatusCode()).body(response);
            }

        } catch (Exception e) {
            System.err.println("❌ ADF: Pipeline trigger failed: " + e.getMessage());
            e.printStackTrace();

            ApiResponse<ADFExecutionResult> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to trigger ADF pipeline: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get ADF Pipeline Status
     * GET /api/adf/status/{runId}
     */
    @GetMapping("/status/{runId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPipelineStatus(@PathVariable String runId) {
        try {
            // This would typically call Azure ADF API to get status
            // For now, return a mock status
            Map<String, Object> status = new HashMap<>();
            status.put("runId", runId);
            status.put("status", "RUNNING");
            status.put("startTime", LocalDateTime.now().minusMinutes(5));
            status.put("progress", "75%");
            
            ApiResponse<Map<String, Object>> response = new ApiResponse<>();
            response.setSuccess(true);
            response.setMessage("Pipeline status retrieved successfully");
            response.setData(status);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            ApiResponse<Map<String, Object>> response = new ApiResponse<>();
            response.setSuccess(false);
            response.setMessage("Failed to get pipeline status: " + e.getMessage());
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // Helper Methods
    
    private ValidationResult validateRequest(ADFTriggerRequest request) {
        if (request.getRegion() == null || request.getRegion().trim().isEmpty()) {
            return new ValidationResult(false, "Region is required");
        }
        if (request.getDatabase() == null || request.getDatabase().trim().isEmpty()) {
            return new ValidationResult(false, "Database is required");
        }
        if (request.getSiteCode() == null || request.getSiteCode().trim().isEmpty()) {
            return new ValidationResult(false, "Site code is required");
        }
        if (request.getPipelineName() == null || request.getPipelineName().trim().isEmpty()) {
            return new ValidationResult(false, "Pipeline name is required");
        }
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            return new ValidationResult(false, "Username is required");
        }
        
        return new ValidationResult(true, null);
    }
    
    private String extractTenantId(String database) {
        // Extract tenant ID from VMS_<TENANTID>_DB pattern
        if (database != null && database.matches("^VMS_.+_DB$")) {
            return database.replaceAll("^VMS_(.+)_DB$", "$1");
        }
        return database; // Return database name if not VMS pattern
    }
    
    private Map<String, Object> buildPipelineParametersFromConfig(ADFTriggerRequest request, String tenantId) {
        Map<String, Object> parameters = new HashMap<>();
        
        // Core parameters from request
        parameters.put("region", request.getRegion());
        parameters.put("database", request.getDatabase());
        parameters.put("tenant", tenantId);
        parameters.put("siteCode", request.getSiteCode());
        parameters.put("server", request.getServer());
        parameters.put("warehouse", request.getWarehouse());
        parameters.put("username", request.getUsername());
        
        // ARIA parameters from request (override defaults if provided)
        parameters.put("ariaUserName", request.getAriaUserName() != null ? request.getAriaUserName() : acdpAriaUser);
        parameters.put("ariaUserPassword", request.getAriaUserPassword() != null ? request.getAriaUserPassword() : acdpAriaPassword);
        parameters.put("ariaHostname", acdpAriaHostname);
        
        // Configuration parameters from properties
        parameters.put("acdpTenant", acdpTenant);
        parameters.put("acdpSiteId", acdpSiteId);
        parameters.put("corePlatformDomain", acdpCorePlatformDomain);
        parameters.put("snowflakeDns", acdpSnowflakeDns);
        parameters.put("snowflakeConsumerDns", acdpSnowflakeConsumerDns);
        parameters.put("snowflakeProviderAccountId", acdpSnowflakeProviderAccountId);
        parameters.put("snowflakeConsumerAccountId", acdpSnowflakeConsumerAccountId);
        
        // DevOps parameters from properties
        parameters.put("devopsStage", devopsStage);
        parameters.put("devopsStageName", devopsStageName);
        parameters.put("devopsStageHostname", devopsStageHostname);
        parameters.put("devopsTenantId", devopsTenantId);
        
        // Pipeline configuration from request
        parameters.put("pipelineName", request.getPipelineName());
        parameters.put("executionMode", request.getExecutionMode());
        parameters.put("timeout", request.getTimeout());
        parameters.put("retryCount", request.getRetryCount());
        parameters.put("priority", request.getPriority());
        
        // Metadata
        parameters.put("requestTimestamp", request.getRequestTimestamp());
        parameters.put("triggeredBy", "DataSyncerX-UI");
        
        return parameters;
    }
    
    /**
     * Get Azure Access Token for Data Factory API authentication
     * In production, this should use proper Azure authentication (Service Principal, Managed Identity, etc.)
     */
    private String getAzureAccessToken(String subscriptionId) {
        try {
            // For development/testing, this simulates an Azure access token
            // In production, you would:
            // 1. Use Azure Identity client library (azure-identity)
            // 2. Configure Service Principal credentials
            // 3. Use Managed Identity if running in Azure
            // 4. Or use Azure CLI authentication for local development
            
            System.out.println("🔐 ADF: Getting Azure access token for subscription: " + subscriptionId);
            
            // For now, return a simulated token structure
            // This should be replaced with actual Azure authentication
            String simulatedToken = "eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiIsIng1dCI6IjdkRC1nZWNOZ1gxWmY3R0xrT3ZwT0IyZGNWQSIsImtpZCI6IjdkRC1nZWNOZ1gxWmY3R0xrT3ZwT0IyZGNWQSJ9";
            
            // TODO: Implement actual Azure authentication
            // Example using Azure Identity:
            /*
            DefaultAzureCredential credential = new DefaultAzureCredentialBuilder().build();
            TokenRequestContext context = new TokenRequestContext();
            context.addScopes("https://management.azure.com/.default");
            AccessToken token = credential.getToken(context).block();
            return token.getToken();
            */
            
            return simulatedToken;
            
        } catch (Exception e) {
            System.err.println("❌ ADF: Failed to get Azure access token: " + e.getMessage());
            throw new RuntimeException("Failed to authenticate with Azure: " + e.getMessage());
        }
    }

    // Inner Classes
    
    static class ValidationResult {
        boolean isValid;
        String message;
        
        public ValidationResult(boolean isValid, String message) {
            this.isValid = isValid;
            this.message = message;
        }
    }

    // Request/Response DTOs
    
    public static class ADFTriggerRequest {
        private String region;
        private String server;
        private String database;
        private String hostname;
        private String warehouse;
        private String username;
        private String ariaUserName;
        private String ariaUserPassword;
        private String siteCode;
        private String pipelineName;
        private String customPipelineName;
        private String executionMode;
        private Integer timeout;
        private Integer retryCount;
        private String priority;
        private String notifications;
        private String requestTimestamp;

        // Getters and Setters
        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }
        
        public String getServer() { return server; }
        public void setServer(String server) { this.server = server; }
        
        public String getDatabase() { return database; }
        public void setDatabase(String database) { this.database = database; }
        
        public String getHostname() { return hostname; }
        public void setHostname(String hostname) { this.hostname = hostname; }
        
        public String getWarehouse() { return warehouse; }
        public void setWarehouse(String warehouse) { this.warehouse = warehouse; }
        
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        
        public String getAriaUserName() { return ariaUserName; }
        public void setAriaUserName(String ariaUserName) { this.ariaUserName = ariaUserName; }
        
        public String getAriaUserPassword() { return ariaUserPassword; }
        public void setAriaUserPassword(String ariaUserPassword) { this.ariaUserPassword = ariaUserPassword; }
        
        public String getSiteCode() { return siteCode; }
        public void setSiteCode(String siteCode) { this.siteCode = siteCode; }
        
        public String getPipelineName() { return pipelineName; }
        public void setPipelineName(String pipelineName) { this.pipelineName = pipelineName; }
        
        public String getCustomPipelineName() { return customPipelineName; }
        public void setCustomPipelineName(String customPipelineName) { this.customPipelineName = customPipelineName; }
        
        public String getExecutionMode() { return executionMode; }
        public void setExecutionMode(String executionMode) { this.executionMode = executionMode; }
        
        public Integer getTimeout() { return timeout; }
        public void setTimeout(Integer timeout) { this.timeout = timeout; }
        
        public Integer getRetryCount() { return retryCount; }
        public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }
        
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        
        public String getNotifications() { return notifications; }
        public void setNotifications(String notifications) { this.notifications = notifications; }
        
        public String getRequestTimestamp() { return requestTimestamp; }
        public void setRequestTimestamp(String requestTimestamp) { this.requestTimestamp = requestTimestamp; }
    }
    
    public static class ADFExecutionResult {
        private String runId;
        private String status;
        private String pipelineName;
        private String region;
        private String tenantId;
        private String siteCode;
        private LocalDateTime triggeredAt;
        private String adfUrl;
        private String subscriptionId;
        private String resourceGroup;
        private String dataFactoryName;

        // Getters and Setters
        public String getRunId() { return runId; }
        public void setRunId(String runId) { this.runId = runId; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getPipelineName() { return pipelineName; }
        public void setPipelineName(String pipelineName) { this.pipelineName = pipelineName; }
        
        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }
        
        public String getTenantId() { return tenantId; }
        public void setTenantId(String tenantId) { this.tenantId = tenantId; }
        
        public String getSiteCode() { return siteCode; }
        public void setSiteCode(String siteCode) { this.siteCode = siteCode; }
        
        public LocalDateTime getTriggeredAt() { return triggeredAt; }
        public void setTriggeredAt(LocalDateTime triggeredAt) { this.triggeredAt = triggeredAt; }
        
        public String getAdfUrl() { return adfUrl; }
        public void setAdfUrl(String adfUrl) { this.adfUrl = adfUrl; }
        
        public String getSubscriptionId() { return subscriptionId; }
        public void setSubscriptionId(String subscriptionId) { this.subscriptionId = subscriptionId; }
        
        public String getResourceGroup() { return resourceGroup; }
        public void setResourceGroup(String resourceGroup) { this.resourceGroup = resourceGroup; }
        
        public String getDataFactoryName() { return dataFactoryName; }
        public void setDataFactoryName(String dataFactoryName) { this.dataFactoryName = dataFactoryName; }
    }
}
