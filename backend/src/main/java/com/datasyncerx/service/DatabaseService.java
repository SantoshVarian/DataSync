package com.datasyncerx.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Service for database operations and management
 */
@Service
public class DatabaseService {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseService.class);
    
    @Autowired
    @Qualifier("environmentDataSources")
    private Map<String, DataSource> environmentDataSources;

    /**
     * Get DataSource for a specific environment
     */
    private DataSource getDataSourceForEnvironment(String environment) {
        String envKey = environment.toLowerCase(); // Convert DEV -> dev, QA -> qa, STG -> stg
        DataSource dataSource = environmentDataSources.get(envKey);
        if (dataSource == null) {
            throw new RuntimeException("No DataSource configured for environment: " + environment);
        }
        return dataSource;
    }

    /**
     * Get list of databases for a specific environment
     */
    public List<String> getDatabaseList(String environment) {
        List<String> databases = new ArrayList<>();
        
        try {
            DataSource dataSource = getDataSourceForEnvironment(environment);
            try (Connection connection = dataSource.getConnection()) {
                logger.info("Fetching databases for environment: {}", environment);
                
                try (Statement statement = connection.createStatement();
                     ResultSet resultSet = statement.executeQuery("SHOW DATABASES")) {
                    
                    while (resultSet.next()) {
                        String dbName = resultSet.getString(2);
                        if (dbName != null && !dbName.trim().isEmpty()) {
                            databases.add(dbName.trim());
                        }
                    }
                }
                
                logger.info("Found {} databases for environment: {}", databases.size(), environment);
            }
        } catch (Exception e) {
            logger.error("Error fetching databases for environment: {}", environment, e);
            throw new RuntimeException("Failed to fetch databases: " + e.getMessage(), e);
        }
        
        return databases;
    }

    /**
     * Fetch databases for the default/current environment (method name expected by controller)
     */
    public List<String> fetchDatabases() {
        // Default to DEV environment for now
        return getDatabaseList("DEV");
    }

    /**
     * Fetch databases for a specific environment (method name expected by controller)
     */
    public List<String> fetchDatabasesByEnvironment(String environment) {
        return getDatabaseList(environment);
    }

    /**
     * Test database connectivity for a specific environment
     */
    public boolean testConnection(String environment) {
        try {
            DataSource dataSource = getDataSourceForEnvironment(environment);
            try (Connection connection = dataSource.getConnection()) {
                DatabaseMetaData metaData = connection.getMetaData();
                logger.info("Successfully connected to {} - Database: {}", 
                           environment, metaData.getDatabaseProductName());
                return true;
            }
        } catch (Exception e) {
            logger.error("Failed to connect to environment: {}", environment, e);
            return false;
        }
    }

    /**
     * Get database connection info for debugging
     */
    public String getConnectionInfo(String environment) {
        try {
            DataSource dataSource = getDataSourceForEnvironment(environment);
            try (Connection connection = dataSource.getConnection()) {
                DatabaseMetaData metaData = connection.getMetaData();
                return String.format("Database: %s, Version: %s, URL: %s", 
                                    metaData.getDatabaseProductName(),
                                    metaData.getDatabaseProductVersion(),
                                    metaData.getURL());
            }
        } catch (Exception e) {
            logger.error("Failed to get connection info for environment: {}", environment, e);
            return "Connection failed: " + e.getMessage();
        }
    }
}