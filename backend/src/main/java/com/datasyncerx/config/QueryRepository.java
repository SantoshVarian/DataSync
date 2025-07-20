package com.datasyncerx.config;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import javax.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Query Repository - Loads SQL queries from properties file
 * This class manages all SQL queries loaded from queries.properties
 */
@Component
public class QueryRepository {
    
    private final Map<String, String> queries = new HashMap<>();
    private final Map<String, String> queryDescriptions = new HashMap<>();
    
    /**
     * Load queries from properties file after bean construction
     */
    @PostConstruct
    public void loadQueries() {
        try {
            ClassPathResource resource = new ClassPathResource("queries.properties");
            Properties properties = new Properties();
            
            try (InputStream inputStream = resource.getInputStream()) {
                properties.load(inputStream);
            }
            
            // Load all queries from properties file
            for (String key : properties.stringPropertyNames()) {
                if (key.startsWith("query.")) {
                    String queryKey = key.substring(6); // Remove "query." prefix
                    String queryText = properties.getProperty(key);
                    queries.put(queryKey.toLowerCase(), queryText);
                }
            }
            
            // Initialize query descriptions
            initializeQueryDescriptions();
            
            System.out.println("Loaded " + queries.size() + " queries from queries.properties");
            
        } catch (IOException e) {
            System.err.println("Failed to load queries from properties file: " + e.getMessage());
            // Fallback to minimal hardcoded queries
            loadFallbackQueries();
        }
    }
    
    /**
     * Initialize query descriptions for documentation
     */
    private void initializeQueryDescriptions() {
        // Database queries
        queryDescriptions.put("show_databases", "Show all databases");
        queryDescriptions.put("database_list", "List databases with details");
        queryDescriptions.put("schema_list", "List schemas with details");
        queryDescriptions.put("table_list", "List tables with details");
        queryDescriptions.put("database_sizes", "Get database sizes");
        queryDescriptions.put("schema_sizes", "Get schema sizes");
        queryDescriptions.put("largest_tables", "Get largest tables");
        
        // Connection queries
        queryDescriptions.put("current_version", "Get Snowflake version");
        queryDescriptions.put("current_role", "Get current role");
        queryDescriptions.put("current_schema", "Get current schema");
        queryDescriptions.put("current_warehouse", "Get current warehouse");
        queryDescriptions.put("current_user", "Get current user");
        queryDescriptions.put("current_session", "Get current session ID");
        
        // Monitoring queries
        queryDescriptions.put("active_sessions", "Count active sessions");
        queryDescriptions.put("session_details", "Get active session details");
        queryDescriptions.put("query_history", "Get recent query history");
        queryDescriptions.put("storage_usage", "Get storage usage statistics");
        queryDescriptions.put("warehouse_usage", "Get warehouse usage statistics");
        
        // Security queries
        queryDescriptions.put("current_grants", "Get current user grants");
        queryDescriptions.put("role_grants", "Get current role grants");
        queryDescriptions.put("user_roles", "Get user role assignments");
        
        // Data queries
        queryDescriptions.put("table_row_counts", "Get table row counts");
        queryDescriptions.put("system_health", "Get system health status");
        
        // Diagnostic queries
        queryDescriptions.put("connection_test", "Test connection and get basic info");
        queryDescriptions.put("permissions_check", "Check current permissions");
        queryDescriptions.put("environment_info", "Get environment information");
    }
    
    /**
     * Fallback queries if properties file cannot be loaded
     */
    private void loadFallbackQueries() {
        queries.put("show_databases", "SHOW DATABASES");
        queries.put("current_version", "SELECT CURRENT_VERSION()");
        queries.put("current_role", "SELECT CURRENT_ROLE()");
        queries.put("current_schema", "SELECT CURRENT_SCHEMA()");
        System.out.println("Loaded " + queries.size() + " fallback queries");
    }
    
    /**
     * Get a query by its key
     * @param queryKey The key identifying the query
     * @return The SQL query string
     */
    public String getQuery(String queryKey) {
        String query = queries.get(queryKey.toLowerCase());
        if (query == null) {
            throw new IllegalArgumentException("Query not found: " + queryKey);
        }
        return query;
    }
    
    /**
     * Get a parameterized query with replacements
     * @param queryKey The key identifying the query
     * @param parameters Map of parameter replacements
     * @return The SQL query string with parameters replaced
     */
    public String getQuery(String queryKey, Map<String, String> parameters) {
        String query = getQuery(queryKey);
        
        if (parameters != null) {
            for (Map.Entry<String, String> param : parameters.entrySet()) {
                query = query.replace("${" + param.getKey() + "}", param.getValue());
            }
        }
        
        return query;
    }
    
    /**
     * Check if a query exists
     * @param queryKey The key to check
     * @return true if query exists, false otherwise
     */
    public boolean hasQuery(String queryKey) {
        return queries.containsKey(queryKey.toLowerCase());
    }
    
    /**
     * Get all available query keys
     * @return Map of all query keys and their descriptions
     */
    public Map<String, String> getAllQueryKeys() {
        return new HashMap<>(queryDescriptions);
    }
    
    /**
     * Add or update a query dynamically
     * @param queryKey The key for the query
     * @param queryText The SQL query text
     */
    public void addQuery(String queryKey, String queryText) {
        queries.put(queryKey.toLowerCase(), queryText);
    }
    
    /**
     * Remove a query
     * @param queryKey The key of the query to remove
     * @return true if query was removed, false if it didn't exist
     */
    public boolean removeQuery(String queryKey) {
        return queries.remove(queryKey.toLowerCase()) != null;
    }
    
    /**
     * Get total number of queries
     * @return Number of queries in repository
     */
    public int getQueryCount() {
        return queries.size();
    }
}
