package com.datasyncerx.service;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * ADF Configuration Service
 * Manages region-specific and tenant-specific configurations for ADF pipeline execution
 */
@Service
public class ADFConfigurationService {

    private static final Logger logger = LoggerFactory.getLogger(ADFConfigurationService.class);

    /**
     * Get region-specific configuration
     */
    public Map<String, Object> getRegionConfiguration(String region, String tenantId) {
        logger.info("Getting configuration for region: {} and tenant: {}", region, tenantId);
        
        Map<String, Object> config = new HashMap<>();
        
        switch (region.toUpperCase()) {
            case "DEV":
                config = getDevConfiguration(tenantId);
                break;
            case "STG":
                config = getStagingConfiguration(tenantId);
                break;
            case "QA":
                config = getQAConfiguration(tenantId);
                break;
            default:
                logger.warn("Unknown region: {}, using default DEV configuration", region);
                config = getDevConfiguration(tenantId);
        }
        
        logger.debug("Configuration for region {} and tenant {}: {}", region, tenantId, config);
        return config;
    }

    /**
     * Get DEV environment configuration
     */
    private Map<String, Object> getDevConfiguration(String tenantId) {
        Map<String, Object> config = new HashMap<>();
        
        // DevOps Configuration
        Map<String, Object> devOps = new HashMap<>();
        Map<String, Object> k8s = new HashMap<>();
        Map<String, String> cluster = new HashMap<>();
        cluster.put("index", "03");
        cluster.put("region", "neu");
        k8s.put("cluster", cluster);
        
        Map<String, Object> az = new HashMap<>();
        az.put("region", "neu");
        az.put("regionName", "North Europe");
        Map<String, String> subscription = new HashMap<>();
        subscription.put("env", "dev");
        subscription.put("index", "01");
        subscription.put("name", "b94558aa-c765-4ee8-9cda-5c486cde1b6a");
        az.put("subscription", subscription);
        
        devOps.put("k8s", k8s);
        devOps.put("az", az);
        devOps.put("stage", "dev");
        devOps.put("stageName", "dev (neu)");
        devOps.put("stagePath", "/analytics/acdp");
        devOps.put("stageHostname", "team-g-neu.dev-varian.io");
        
        Map<String, String> tenant = new HashMap<>();
        tenant.put("id", tenantId);
        devOps.put("tenant", tenant);
        
        // App Configuration
        Map<String, Object> app = new HashMap<>();
        Map<String, Object>[] csm = new Map[2];
        csm[0] = Map.of("key", "CustomerAccountName", "value", "NextGen ACDP");
        csm[1] = Map.of("key", "AssetId", "value", "n/a");
        app.put("csm", csm);
        devOps.put("app", app);
        
        config.put("devOps", devOps);
        
        // ACDP Configuration
        Map<String, Object> acdp = new HashMap<>();
        acdp.put("tenant", tenantId);
        
        Map<String, String> aria = new HashMap<>();
        aria.put("hostname", "localhost");
        aria.put("user", "${ARIA_USER}");
        aria.put("password", "${ARIA_PASSWORD}");
        acdp.put("aria", aria);
        
        Map<String, Object> trigger = new HashMap<>();
        trigger.put("siteid", "${FROM_UI}");
        trigger.put("recurrence", "");
        trigger.put("isaurastaging", true);
        trigger.put("isacdpstaging", true);
        trigger.put("isdw", true);
        acdp.put("trigger", trigger);
        
        Map<String, String> coreplatform = new HashMap<>();
        coreplatform.put("domain", "dev-varian.io");
        acdp.put("coreplatform", coreplatform);
        
        Map<String, Object> snowflake = new HashMap<>();
        snowflake.put("dns", "variananalytics_eng.switzerland-north.azure");
        
        Map<String, Object> consumer = new HashMap<>();
        consumer.put("dns", "shs-varian_devdatashare_azure_switzerland_north");
        Map<String, String> consumerAccount = new HashMap<>();
        consumerAccount.put("id", "PL82976");
        consumer.put("account", consumerAccount);
        snowflake.put("consumer", consumer);
        
        Map<String, Object> provider = new HashMap<>();
        Map<String, String> providerAccount = new HashMap<>();
        providerAccount.put("id", "VARIANANALYTICS_ENG");
        provider.put("account", providerAccount);
        snowflake.put("provider", provider);
        
        acdp.put("snowflake", snowflake);
        acdp.put("swagger-ui", Map.of("enabled", true));
        
        config.put("acdp", acdp);
        
        // UCE Configuration
        Map<String, Object> uce = new HashMap<>();
        Map<String, Object> servicebus = new HashMap<>();
        Map<String, String> connection = new HashMap<>();
        connection.put("string", "${dev01-securityaudit-pcs}");
        servicebus.put("connection", connection);
        uce.put("servicebus", servicebus);
        config.put("uce", uce);
        
        // Dynatrace Configuration
        config.put("dynatrace", Map.of("enabled", true));
        
        // UAP ACDP Infra Configuration
        Map<String, Object> uapacdpinfra = new HashMap<>();
        Map<String, String> tag = new HashMap<>();
        tag.put("dynatraceinstance", "prg77597");
        uapacdpinfra.put("tag", tag);
        config.put("uapacdpinfra", uapacdpinfra);
        
        return config;
    }

    /**
     * Get STG environment configuration
     */
    private Map<String, Object> getStagingConfiguration(String tenantId) {
        Map<String, Object> config = new HashMap<>();
        
        // DevOps Configuration for STG
        Map<String, Object> devOps = new HashMap<>();
        Map<String, Object> k8s = new HashMap<>();
        Map<String, String> cluster = new HashMap<>();
        cluster.put("index", "04");
        cluster.put("region", "eus");
        k8s.put("cluster", cluster);
        
        Map<String, Object> az = new HashMap<>();
        az.put("region", "eus");
        az.put("regionName", "East US");
        Map<String, String> subscription = new HashMap<>();
        subscription.put("env", "stg");
        subscription.put("index", "02");
        subscription.put("name", "a94558bb-c765-4ee8-9cda-5c486cde1b6b");
        az.put("subscription", subscription);
        
        devOps.put("k8s", k8s);
        devOps.put("az", az);
        devOps.put("stage", "stg");
        devOps.put("stageName", "stg (eus)");
        devOps.put("stagePath", "/analytics/acdp");
        devOps.put("stageHostname", "team-g-eus.stg-varian.io");
        
        Map<String, String> tenant = new HashMap<>();
        tenant.put("id", tenantId);
        devOps.put("tenant", tenant);
        
        // App Configuration
        Map<String, Object> app = new HashMap<>();
        Map<String, Object>[] csm = new Map[2];
        csm[0] = Map.of("key", "CustomerAccountName", "value", "NextGen ACDP STG");
        csm[1] = Map.of("key", "AssetId", "value", "n/a");
        app.put("csm", csm);
        devOps.put("app", app);
        
        config.put("devOps", devOps);
        
        // ACDP Configuration for STG
        Map<String, Object> acdp = new HashMap<>();
        acdp.put("tenant", tenantId);
        
        Map<String, String> aria = new HashMap<>();
        aria.put("hostname", "stg-aria-host");
        aria.put("user", "${ARIA_USER}");
        aria.put("password", "${ARIA_PASSWORD}");
        acdp.put("aria", aria);
        
        Map<String, Object> trigger = new HashMap<>();
        trigger.put("siteid", "${FROM_UI}");
        trigger.put("recurrence", "");
        trigger.put("isaurastaging", true);
        trigger.put("isacdpstaging", true);
        trigger.put("isdw", true);
        acdp.put("trigger", trigger);
        
        Map<String, String> coreplatform = new HashMap<>();
        coreplatform.put("domain", "stg-varian.io");
        acdp.put("coreplatform", coreplatform);
        
        Map<String, Object> snowflake = new HashMap<>();
        snowflake.put("dns", "shs-varian_stg_azure_eastus");
        
        Map<String, Object> consumer = new HashMap<>();
        consumer.put("dns", "shs-varian_stgdatashare_azure_eastus");
        Map<String, String> consumerAccount = new HashMap<>();
        consumerAccount.put("id", "STG82976");
        consumer.put("account", consumerAccount);
        snowflake.put("consumer", consumer);
        
        Map<String, Object> provider = new HashMap<>();
        Map<String, String> providerAccount = new HashMap<>();
        providerAccount.put("id", "SHS_VARIAN_STG");
        provider.put("account", providerAccount);
        snowflake.put("provider", provider);
        
        acdp.put("snowflake", snowflake);
        acdp.put("swagger-ui", Map.of("enabled", false));
        
        config.put("acdp", acdp);
        
        // UCE Configuration for STG
        Map<String, Object> uce = new HashMap<>();
        Map<String, Object> servicebus = new HashMap<>();
        Map<String, String> connection = new HashMap<>();
        connection.put("string", "${stg01-securityaudit-pcs}");
        servicebus.put("connection", connection);
        uce.put("servicebus", servicebus);
        config.put("uce", uce);
        
        // Dynatrace Configuration
        config.put("dynatrace", Map.of("enabled", true));
        
        // UAP ACDP Infra Configuration for STG
        Map<String, Object> uapacdpinfra = new HashMap<>();
        Map<String, String> tag = new HashMap<>();
        tag.put("dynatraceinstance", "stg77598");
        uapacdpinfra.put("tag", tag);
        config.put("uapacdpinfra", uapacdpinfra);
        
        return config;
    }

    /**
     * Get QA environment configuration
     */
    private Map<String, Object> getQAConfiguration(String tenantId) {
        Map<String, Object> config = new HashMap<>();
        
        // DevOps Configuration for QA
        Map<String, Object> devOps = new HashMap<>();
        Map<String, Object> k8s = new HashMap<>();
        Map<String, String> cluster = new HashMap<>();
        cluster.put("index", "05");
        cluster.put("region", "eus");
        k8s.put("cluster", cluster);
        
        Map<String, Object> az = new HashMap<>();
        az.put("region", "eus");
        az.put("regionName", "East US");
        Map<String, String> subscription = new HashMap<>();
        subscription.put("env", "qa");
        subscription.put("index", "03");
        subscription.put("name", "c94558cc-c765-4ee8-9cda-5c486cde1b6c");
        az.put("subscription", subscription);
        
        devOps.put("k8s", k8s);
        devOps.put("az", az);
        devOps.put("stage", "qa");
        devOps.put("stageName", "qa (eus)");
        devOps.put("stagePath", "/analytics/acdp");
        devOps.put("stageHostname", "team-g-eus.qa-varian.io");
        
        Map<String, String> tenant = new HashMap<>();
        tenant.put("id", tenantId);
        devOps.put("tenant", tenant);
        
        // App Configuration
        Map<String, Object> app = new HashMap<>();
        Map<String, Object>[] csm = new Map[2];
        csm[0] = Map.of("key", "CustomerAccountName", "value", "NextGen ACDP QA");
        csm[1] = Map.of("key", "AssetId", "value", "n/a");
        app.put("csm", csm);
        devOps.put("app", app);
        
        config.put("devOps", devOps);
        
        // ACDP Configuration for QA
        Map<String, Object> acdp = new HashMap<>();
        acdp.put("tenant", tenantId);
        
        Map<String, String> aria = new HashMap<>();
        aria.put("hostname", "qa-aria-host");
        aria.put("user", "${ARIA_USER}");
        aria.put("password", "${ARIA_PASSWORD}");
        acdp.put("aria", aria);
        
        Map<String, Object> trigger = new HashMap<>();
        trigger.put("siteid", "${FROM_UI}");
        trigger.put("recurrence", "");
        trigger.put("isaurastaging", true);
        trigger.put("isacdpstaging", true);
        trigger.put("isdw", true);
        acdp.put("trigger", trigger);
        
        Map<String, String> coreplatform = new HashMap<>();
        coreplatform.put("domain", "qa-varian.io");
        acdp.put("coreplatform", coreplatform);
        
        Map<String, Object> snowflake = new HashMap<>();
        snowflake.put("dns", "shs-varian_qa_azure_eastus");
        
        Map<String, Object> consumer = new HashMap<>();
        consumer.put("dns", "shs-varian_qadatashare_azure_eastus");
        Map<String, String> consumerAccount = new HashMap<>();
        consumerAccount.put("id", "QA82976");
        consumer.put("account", consumerAccount);
        snowflake.put("consumer", consumer);
        
        Map<String, Object> provider = new HashMap<>();
        Map<String, String> providerAccount = new HashMap<>();
        providerAccount.put("id", "SHS_VARIAN_QA");
        provider.put("account", providerAccount);
        snowflake.put("provider", provider);
        
        acdp.put("snowflake", snowflake);
        acdp.put("swagger-ui", Map.of("enabled", false));
        
        config.put("acdp", acdp);
        
        // UCE Configuration for QA
        Map<String, Object> uce = new HashMap<>();
        Map<String, Object> servicebus = new HashMap<>();
        Map<String, String> connection = new HashMap<>();
        connection.put("string", "${qa01-securityaudit-pcs}");
        servicebus.put("connection", connection);
        uce.put("servicebus", servicebus);
        config.put("uce", uce);
        
        // Dynatrace Configuration
        config.put("dynatrace", Map.of("enabled", true));
        
        // UAP ACDP Infra Configuration for QA
        Map<String, Object> uapacdpinfra = new HashMap<>();
        Map<String, String> tag = new HashMap<>();
        tag.put("dynatraceinstance", "qa77599");
        uapacdpinfra.put("tag", tag);
        config.put("uapacdpinfra", uapacdpinfra);
        
        return config;
    }

    /**
     * Extract tenant ID from database name
     */
    public String extractTenantIdFromDatabase(String databaseName) {
        if (databaseName != null && databaseName.matches("^VMS_(.+?)_DB$")) {
            String tenantId = databaseName.replaceFirst("^VMS_(.+?)_DB$", "$1");
            logger.debug("Extracted tenant ID '{}' from database name '{}'", tenantId, databaseName);
            return tenantId;
        }
        logger.warn("Could not extract tenant ID from database name: {}", databaseName);
        return "DEFAULT_TENANT";
    }

    /**
     * Get pipeline-specific configuration
     */
    public Map<String, Object> getPipelineConfiguration(String region, String pipelineName, String tenantId) {
        Map<String, Object> baseConfig = getRegionConfiguration(region, tenantId);
        Map<String, Object> pipelineConfig = new HashMap<>(baseConfig);
        
        // Add pipeline-specific settings
        Map<String, Object> pipeline = new HashMap<>();
        pipeline.put("name", pipelineName);
        pipeline.put("region", region);
        pipeline.put("tenant", tenantId);
        
        // Pipeline type specific configurations
        switch (pipelineName.toLowerCase()) {
            case "data-ingestion-pipeline":
                pipeline.put("type", "ingestion");
                pipeline.put("parallelism", 4);
                pipeline.put("batchSize", 1000);
                break;
            case "etl-transformation-pipeline":
                pipeline.put("type", "transformation");
                pipeline.put("parallelism", 8);
                pipeline.put("memoryLimit", "4Gi");
                break;
            case "data-quality-pipeline":
                pipeline.put("type", "quality");
                pipeline.put("validationRules", "strict");
                break;
            case "incremental-load-pipeline":
                pipeline.put("type", "incremental");
                pipeline.put("checkpointEnabled", true);
                break;
            default:
                pipeline.put("type", "custom");
        }
        
        pipelineConfig.put("pipeline", pipeline);
        
        return pipelineConfig;
    }
}
