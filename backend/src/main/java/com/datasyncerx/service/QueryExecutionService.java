package com.datasyncerx.service;

import com.datasyncerx.config.QueryRepository;
import com.datasyncerx.config.ConnectionRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/**
 * Query Execution Service
 * Handles execution of predefined queries from QueryRepository across different environments
 */
@Service
public class QueryExecutionService {
    
    @Autowired
    private QueryRepository queryRepository;
    
    @Autowired
    private ApplicationContext applicationContext;
    
    @Autowired
    private ConnectionRegistry connectionRegistry;
    
    /**
     * Get DataSource for specific environment
     */
    private DataSource getDataSourceForEnvironment(String environment) {
        try {
            String beanName = environment.toLowerCase() + "DataSource";
            return applicationContext.getBean(beanName, DataSource.class);
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Execute a query by key for specific environment
     * @param queryKey The key identifying the query
     * @param environment The environment to execute against
     * @return Query execution result
     */
    public QueryExecutionResult executeQuery(String queryKey, String environment) {
        return executeQuery(queryKey, environment, null);
    }
    
    /**
     * Execute a parameterized query by key for specific environment
     * @param queryKey The key identifying the query
     * @param environment The environment to execute against
     * @param parameters Parameters for query substitution
     * @return Query execution result
     */
    public QueryExecutionResult executeQuery(String queryKey, String environment, Map<String, String> parameters) {
        QueryExecutionResult result = new QueryExecutionResult();
        result.setQueryKey(queryKey);
        result.setEnvironment(environment);
        result.setStartTime(System.currentTimeMillis());
        
        try {
            // Validate environment
            if (!connectionRegistry.hasConnection(environment.toLowerCase())) {
                result.setSuccess(false);
                result.setErrorMessage("Environment '" + environment + "' not found in connection registry");
                return result;
            }
            
            // Get DataSource
            DataSource dataSource = getDataSourceForEnvironment(environment.toLowerCase());
            if (dataSource == null) {
                result.setSuccess(false);
                result.setErrorMessage("DataSource not available for environment '" + environment + "' (profile may not be active)");
                return result;
            }
            
            // Get query
            String queryText;
            try {
                queryText = queryRepository.getQuery(queryKey, parameters);
                result.setQueryText(queryText);
            } catch (IllegalArgumentException e) {
                result.setSuccess(false);
                result.setErrorMessage("Query not found: " + queryKey);
                return result;
            }
            
            // Execute query
            try (Connection connection = dataSource.getConnection();
                 Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(queryText)) {
                
                // Get result metadata
                ResultSetMetaData metaData = resultSet.getMetaData();
                int columnCount = metaData.getColumnCount();
                
                List<String> columnNames = new ArrayList<>();
                for (int i = 1; i <= columnCount; i++) {
                    columnNames.add(metaData.getColumnName(i));
                }
                result.setColumnNames(columnNames);
                
                // Get result data
                List<List<Object>> rows = new ArrayList<>();
                while (resultSet.next()) {
                    List<Object> row = new ArrayList<>();
                    for (int i = 1; i <= columnCount; i++) {
                        row.add(resultSet.getObject(i));
                    }
                    rows.add(row);
                }
                result.setRows(rows);
                result.setRowCount(rows.size());
                result.setSuccess(true);
                
            } catch (SQLException e) {
                result.setSuccess(false);
                result.setErrorMessage("Query execution failed: " + e.getMessage());
                result.setSqlState(e.getSQLState());
                result.setErrorCode(e.getErrorCode());
            }
            
        } catch (Exception e) {
            result.setSuccess(false);
            result.setErrorMessage("Unexpected error: " + e.getMessage());
        } finally {
            result.setEndTime(System.currentTimeMillis());
            result.setExecutionTimeMs(result.getEndTime() - result.getStartTime());
        }
        
        return result;
    }
    
    /**
     * Execute the show_databases query for specific environment
     * @param environment The environment to execute against
     * @return List of database names
     */
    public List<String> showDatabases(String environment) {
        QueryExecutionResult result = executeQuery("show_databases", environment);
        List<String> databases = new ArrayList<>();
        
        if (result.isSuccess() && result.getRows() != null) {
            for (List<Object> row : result.getRows()) {
                if (!row.isEmpty() && row.get(0) != null) {
                    databases.add(row.get(0).toString());
                }
            }
        }
        
        return databases;
    }
    
    /**
     * Get all available queries
     * @return Map of query keys and descriptions
     */
    public Map<String, String> getAvailableQueries() {
        return queryRepository.getAllQueryKeys();
    }
    
    /**
     * Check if a query exists
     * @param queryKey The query key to check
     * @return true if query exists
     */
    public boolean hasQuery(String queryKey) {
        return queryRepository.hasQuery(queryKey);
    }
    
    /**
     * Query Execution Result class
     */
    public static class QueryExecutionResult {
        private String queryKey;
        private String queryText;
        private String environment;
        private boolean success;
        private String errorMessage;
        private String sqlState;
        private int errorCode;
        private List<String> columnNames;
        private List<List<Object>> rows;
        private int rowCount;
        private long startTime;
        private long endTime;
        private long executionTimeMs;
        
        // Getters and Setters
        public String getQueryKey() {
            return queryKey;
        }
        
        public void setQueryKey(String queryKey) {
            this.queryKey = queryKey;
        }
        
        public String getQueryText() {
            return queryText;
        }
        
        public void setQueryText(String queryText) {
            this.queryText = queryText;
        }
        
        public String getEnvironment() {
            return environment;
        }
        
        public void setEnvironment(String environment) {
            this.environment = environment;
        }
        
        public boolean isSuccess() {
            return success;
        }
        
        public void setSuccess(boolean success) {
            this.success = success;
        }
        
        public String getErrorMessage() {
            return errorMessage;
        }
        
        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }
        
        public String getSqlState() {
            return sqlState;
        }
        
        public void setSqlState(String sqlState) {
            this.sqlState = sqlState;
        }
        
        public int getErrorCode() {
            return errorCode;
        }
        
        public void setErrorCode(int errorCode) {
            this.errorCode = errorCode;
        }
        
        public List<String> getColumnNames() {
            return columnNames;
        }
        
        public void setColumnNames(List<String> columnNames) {
            this.columnNames = columnNames;
        }
        
        public List<List<Object>> getRows() {
            return rows;
        }
        
        public void setRows(List<List<Object>> rows) {
            this.rows = rows;
        }
        
        public int getRowCount() {
            return rowCount;
        }
        
        public void setRowCount(int rowCount) {
            this.rowCount = rowCount;
        }
        
        public long getStartTime() {
            return startTime;
        }
        
        public void setStartTime(long startTime) {
            this.startTime = startTime;
        }
        
        public long getEndTime() {
            return endTime;
        }
        
        public void setEndTime(long endTime) {
            this.endTime = endTime;
        }
        
        public long getExecutionTimeMs() {
            return executionTimeMs;
        }
        
        public void setExecutionTimeMs(long executionTimeMs) {
            this.executionTimeMs = executionTimeMs;
        }
    }
}
