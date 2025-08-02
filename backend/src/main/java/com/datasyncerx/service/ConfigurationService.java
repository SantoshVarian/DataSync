package com.datasyncerx.service;

import org.springframework.stereotype.Service;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class ConfigurationService {
    
    private static final Logger logger = LoggerFactory.getLogger(ConfigurationService.class);
    
    private Properties commonProperties;
    private Map<String, Properties> regionProperties = new ConcurrentHashMap<>();
    
    @PostConstruct
    public void init() {
        loadCommonProperties();
        loadRegionProperties();
    }
    
    private void loadCommonProperties() {
        try {
            commonProperties = new Properties();
            Resource resource = new ClassPathResource("acdp-common.properties");
            try (InputStream inputStream = resource.getInputStream()) {
                commonProperties.load(inputStream);
                logger.info("Loaded common properties: {} entries", commonProperties.size());
            }
        } catch (IOException e) {
            logger.error("Failed to load common properties", e);
            commonProperties = new Properties(); // Initialize empty properties
        }
    }
    
    private void loadRegionProperties() {
        String[] regions = {"dev", "stg", "qa"};
        
        for (String region : regions) {
            try {
                Properties props = new Properties();
                Resource resource = new ClassPathResource("acdp-" + region + ".properties");
                try (InputStream inputStream = resource.getInputStream()) {
                    props.load(inputStream);
                    regionProperties.put(region.toLowerCase(), props);
                    logger.info("Loaded {} properties: {} entries", region, props.size());
                }
            } catch (IOException e) {
                logger.warn("Failed to load properties for region: {}", region, e);
                regionProperties.put(region.toLowerCase(), new Properties());
            }
        }
    }
    
    /**
     * Get configuration value for a specific region
     * First checks region-specific properties, then falls back to common properties
     */
    public String getProperty(String region, String key) {
        if (region != null) {
            Properties regionProps = regionProperties.get(region.toLowerCase());
            if (regionProps != null && regionProps.containsKey(key)) {
                return regionProps.getProperty(key);
            }
        }
        
        return commonProperties.getProperty(key);
    }
    
    /**
     * Get configuration value for a specific region with default value
     */
    public String getProperty(String region, String key, String defaultValue) {
        String value = getProperty(region, key);
        return value != null ? value : defaultValue;
    }
    
    /**
     * Get all properties for a specific region (merged with common properties)
     */
    public Map<String, String> getAllProperties(String region) {
        Map<String, String> mergedProperties = new HashMap<>();
        
        // Add common properties first
        for (String key : commonProperties.stringPropertyNames()) {
            mergedProperties.put(key, commonProperties.getProperty(key));
        }
        
        // Override with region-specific properties
        if (region != null) {
            Properties regionProps = regionProperties.get(region.toLowerCase());
            if (regionProps != null) {
                for (String key : regionProps.stringPropertyNames()) {
                    mergedProperties.put(key, regionProps.getProperty(key));
                }
            }
        }
        
        return mergedProperties;
    }
    
    /**
     * Get Azure Data Factory configuration for a specific region
     */
    public Map<String, String> getADFConfiguration(String region) {
        Map<String, String> adfConfig = new HashMap<>();
        Map<String, String> allProps = getAllProperties(region);
        
        // Filter ADF-related properties
        for (Map.Entry<String, String> entry : allProps.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith("adf.") || key.startsWith("azure.") || 
                key.startsWith("devOps.") || key.startsWith("acdp.")) {
                adfConfig.put(key, entry.getValue());
            }
        }
        
        return adfConfig;
    }
    
    /**
     * Get Snowflake configuration for a specific region
     */
    public Map<String, String> getSnowflakeConfiguration(String region) {
        Map<String, String> snowflakeConfig = new HashMap<>();
        Map<String, String> allProps = getAllProperties(region);
        
        // Filter Snowflake-related properties
        for (Map.Entry<String, String> entry : allProps.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith("acdp.snowflake.")) {
                snowflakeConfig.put(key, entry.getValue());
            }
        }
        
        return snowflakeConfig;
    }
    
    /**
     * Reload all properties (useful for configuration updates)
     */
    public void reloadProperties() {
        logger.info("Reloading all properties...");
        loadCommonProperties();
        loadRegionProperties();
        logger.info("Properties reloaded successfully");
    }
    
    /**
     * Get available regions
     */
    public String[] getAvailableRegions() {
        return regionProperties.keySet().toArray(new String[0]);
    }
}
