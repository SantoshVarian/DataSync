package com.datasyncerx.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Azure CLI ADF Service for executing ADF pipelines using Azure CLI commands
 * This service uses Azure CLI with user authentication (not managed identity for local dev)
 */
@Service
public class AzureCLIADFService {

    private static final Logger logger = LoggerFactory.getLogger(AzureCLIADFService.class);
    private static final String AZURE_CLI_WINDOWS_PATH = "C:\\Program Files (x86)\\Microsoft SDKs\\Azure\\CLI2\\wbin\\az.cmd";
    private static final String AZURE_CLI_COMMAND = "az";

    /**
     * Get the correct Azure CLI command path
     */
    private String getAzureCLICommand() {
        // On Windows, try the full path first
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) {
            try {
                ProcessBuilder testBuilder = new ProcessBuilder(AZURE_CLI_WINDOWS_PATH, "--version");
                Process testProcess = testBuilder.start();
                boolean finished = testProcess.waitFor(5, TimeUnit.SECONDS);
                if (finished && testProcess.exitValue() == 0) {
                    logger.debug("Using Azure CLI from: {}", AZURE_CLI_WINDOWS_PATH);
                    return AZURE_CLI_WINDOWS_PATH;
                }
            } catch (Exception e) {
                logger.debug("Azure CLI not found at Windows path: {}, trying 'az' command", e.getMessage());
            }
        }
        return AZURE_CLI_COMMAND;
    }

    /**
     * Execute ADF Pipeline using Azure CLI
     */
    public AzureCLIResult executePipeline(String subscriptionId, String resourceGroup, String dataFactoryName, 
                                         String pipelineName, Map<String, Object> parameters) {
        try {
            logger.info("Executing ADF pipeline using Azure CLI - Pipeline: {}, Resource Group: {}, Data Factory: {}", 
                       pipelineName, resourceGroup, dataFactoryName);

            // Step 1: Check if user is already logged in
            AzureCLIResult loginCheckResult = checkAzureLogin();
            if (!loginCheckResult.isSuccess()) {
                logger.error("User not logged in via Azure CLI. Please run 'az login' first: {}", loginCheckResult.getErrorMessage());
                return new AzureCLIResult(false, null, "Authentication required: Please run 'az login' manually first, then try again");
            } else {
                logger.info("User already authenticated with Azure CLI");
            }

            // Step 2: Set subscription
            AzureCLIResult subscriptionResult = setSubscription(subscriptionId);
            if (!subscriptionResult.isSuccess()) {
                logger.error("Failed to set subscription: {}", subscriptionResult.getErrorMessage());
                return subscriptionResult;
            }

            // Step 3: Execute the pipeline
            AzureCLIResult pipelineResult = triggerPipeline(resourceGroup, dataFactoryName, pipelineName, parameters);
            
            logger.info("Pipeline execution completed with status: {}", pipelineResult.isSuccess() ? "SUCCESS" : "FAILED");
            return pipelineResult;

        } catch (Exception e) {
            logger.error("Error executing ADF pipeline via Azure CLI", e);
            return new AzureCLIResult(false, null, "Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Check if user is already logged in to Azure CLI
     */
    private AzureCLIResult checkAzureLogin() {
        try {
            logger.info("Checking Azure CLI login status...");
            
            String azCommand = getAzureCLICommand();
            List<String> command = new ArrayList<>();
            command.add(azCommand);
            command.add("account");
            command.add("show");
            
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);
            
            Process process = processBuilder.start();
            String output = readProcessOutput(process);
            
            boolean finished = process.waitFor(15, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new AzureCLIResult(false, null, "Login check timeout");
            }
            
            int exitCode = process.exitValue();
            
            if (exitCode == 0) {
                logger.info("Azure CLI login verified successfully");
                return new AzureCLIResult(true, output, null);
            } else {
                logger.warn("User not logged in to Azure CLI. Exit code: {}", exitCode);
                return new AzureCLIResult(false, null, "Not logged in");
            }
            
        } catch (Exception e) {
            logger.error("Error checking Azure CLI login status", e);
            return new AzureCLIResult(false, null, "Login check error: " + e.getMessage());
        }
    }

    /**
     * Set Azure subscription
     */
    private AzureCLIResult setSubscription(String subscriptionId) {
        try {
            logger.info("Setting Azure subscription: {}", subscriptionId);
            
            String azCommand = getAzureCLICommand();
            List<String> command = new ArrayList<>();
            command.add(azCommand);
            command.add("account");
            command.add("set");
            command.add("--subscription");
            command.add(subscriptionId);
            
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);
            
            Process process = processBuilder.start();
            String output = readProcessOutput(process);
            
            boolean finished = process.waitFor(30, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new AzureCLIResult(false, null, "Set subscription timeout");
            }
            
            int exitCode = process.exitValue();
            
            if (exitCode == 0) {
                logger.info("Successfully set subscription: {}", subscriptionId);
                return new AzureCLIResult(true, output, null);
            } else {
                logger.error("Failed to set subscription. Exit code: {}, Output: {}", exitCode, output);
                return new AzureCLIResult(false, null, "Set subscription failed: " + output);
            }
            
        } catch (Exception e) {
            logger.error("Error setting subscription", e);
            return new AzureCLIResult(false, null, "Set subscription error: " + e.getMessage());
        }
    }

    /**
     * Trigger ADF Pipeline
     */
    private AzureCLIResult triggerPipeline(String resourceGroup, String dataFactoryName, String pipelineName, 
                                          Map<String, Object> parameters) {
        try {
            logger.info("Triggering ADF pipeline: {} in data factory: {}", pipelineName, dataFactoryName);
            
            String azCommand = getAzureCLICommand();
            List<String> command = new ArrayList<>();
            command.add(azCommand);
            command.add("datafactory");
            command.add("pipeline");
            command.add("create-run");
            command.add("--resource-group");
            command.add(resourceGroup);
            command.add("--factory-name");
            command.add(dataFactoryName);
            command.add("--pipeline-name");
            command.add(pipelineName);
            
            // Add parameters if provided
            if (parameters != null && !parameters.isEmpty()) {
                command.add("--parameters");
                command.add(buildParametersJson(parameters));
            }
            
            logger.info("Executing Azure CLI command: {}", String.join(" ", command));
            
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);
            
            Process process = processBuilder.start();
            String output = readProcessOutput(process);
            
            boolean finished = process.waitFor(120, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new AzureCLIResult(false, null, "Pipeline execution timeout");
            }
            
            int exitCode = process.exitValue();
            
            if (exitCode == 0) {
                logger.info("Successfully triggered ADF pipeline. Output: {}", output);
                // Extract run ID from output if possible
                String runId = extractRunIdFromOutput(output);
                return new AzureCLIResult(true, runId != null ? runId : output, null);
            } else {
                logger.error("Failed to trigger pipeline. Exit code: {}, Output: {}", exitCode, output);
                return new AzureCLIResult(false, null, "Pipeline execution failed: " + output);
            }
            
        } catch (Exception e) {
            logger.error("Error triggering pipeline", e);
            return new AzureCLIResult(false, null, "Pipeline trigger error: " + e.getMessage());
        }
    }

    /**
     * Get pipeline run status
     */
    public AzureCLIResult getPipelineRunStatus(String subscriptionId, String resourceGroup, String dataFactoryName, String runId) {
        try {
            logger.info("Getting pipeline run status for run ID: {}", runId);
            
            String azCommand = getAzureCLICommand();
            List<String> command = new ArrayList<>();
            command.add(azCommand);
            command.add("datafactory");
            command.add("pipeline-run");
            command.add("show");
            command.add("--resource-group");
            command.add(resourceGroup);
            command.add("--factory-name");
            command.add(dataFactoryName);
            command.add("--run-id");
            command.add(runId);
            
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);
            
            Process process = processBuilder.start();
            String output = readProcessOutput(process);
            
            boolean finished = process.waitFor(30, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new AzureCLIResult(false, null, "Status check timeout");
            }
            
            int exitCode = process.exitValue();
            
            if (exitCode == 0) {
                return new AzureCLIResult(true, output, null);
            } else {
                return new AzureCLIResult(false, null, "Status check failed: " + output);
            }
            
        } catch (Exception e) {
            logger.error("Error getting pipeline status", e);
            return new AzureCLIResult(false, null, "Status check error: " + e.getMessage());
        }
    }

    /**
     * Read process output
     */
    private String readProcessOutput(Process process) throws IOException {
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
                logger.debug("Azure CLI Output: {}", line);
            }
        }
        return output.toString();
    }

    /**
     * Build parameters JSON string with proper escaping for Windows command line
     */
    private String buildParametersJson(Map<String, Object> parameters) {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : parameters.entrySet()) {
            if (!first) {
                json.append(",");
            }
            json.append("\\\"").append(entry.getKey()).append("\\\":");
            
            Object value = entry.getValue();
            if (value == null) {
                json.append("null");
            } else if (value instanceof String) {
                json.append("\\\"").append(value).append("\\\"");
            } else {
                json.append("\\\"").append(value).append("\\\"");
            }
            first = false;
        }
        json.append("}");
        logger.debug("Built parameters JSON: {}", json.toString());
        return json.toString();
    }

    /**
     * Extract run ID from Azure CLI output
     */
    private String extractRunIdFromOutput(String output) {
        try {
            // Look for run ID in the output (usually a GUID)
            String[] lines = output.split("\n");
            for (String line : lines) {
                if (line.contains("runId") || line.matches(".*[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}.*")) {
                    // Extract GUID pattern
                    java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
                    java.util.regex.Matcher matcher = pattern.matcher(line);
                    if (matcher.find()) {
                        return matcher.group();
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("Failed to extract run ID from output", e);
        }
        
        // If we can't extract the run ID, generate a random one for tracking
        return UUID.randomUUID().toString();
    }

    /**
     * Check if Azure CLI is available
     */
    public boolean isAzureCLIAvailable() {
        try {
            String azCommand = getAzureCLICommand();
            ProcessBuilder processBuilder = new ProcessBuilder(azCommand, "--version");
            Process process = processBuilder.start();
            boolean finished = process.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (Exception e) {
            logger.error("Error checking Azure CLI availability", e);
            return false;
        }
    }

    /**
     * Azure CLI Result class
     */
    public static class AzureCLIResult {
        private final boolean success;
        private final String output;
        private final String errorMessage;

        public AzureCLIResult(boolean success, String output, String errorMessage) {
            this.success = success;
            this.output = output;
            this.errorMessage = errorMessage;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getOutput() {
            return output;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
