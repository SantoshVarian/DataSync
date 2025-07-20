package com.datasyncerx.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO for creating dynamic connections from UI selections
 * Used for DV-ETL dynamic connection management
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CreateConnectionRequest {

    private String region;
    private String serverUrl;
    private String database;
    private String username;
    private String password;
    private String warehouse;
    private String schema;
    private String environment;
    private String connectionName;
    private boolean isSSL = true;

    // Default constructor
    public CreateConnectionRequest() {
    }

    // Constructor for UI-based creation (minimal parameters)
    public CreateConnectionRequest(String region, String database, String username) {
        this.region = region;
        this.database = database;
        this.username = username;
        this.isSSL = true;
        this.warehouse = "ETL_WH"; // Default warehouse for ETL
        this.schema = "CNFG"; // Default schema
    }

    // Full constructor
    public CreateConnectionRequest(String region, String serverUrl, String database, 
                                 String username, String password, String warehouse, 
                                 String schema, String environment) {
        this.region = region;
        this.serverUrl = serverUrl;
        this.database = database;
        this.username = username;
        this.password = password;
        this.warehouse = warehouse;
        this.schema = schema;
        this.environment = environment;
        this.isSSL = true;
    }

    // Getters and Setters
    public String getRegion() {
        // Fall back to environment if region is not set
        return region != null ? region : environment;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public void setServerUrl(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getWarehouse() {
        return warehouse;
    }

    public void setWarehouse(String warehouse) {
        this.warehouse = warehouse;
    }

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }

    public String getEnvironment() {
        return environment;
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }

    public String getConnectionName() {
        return connectionName;
    }

    public void setConnectionName(String connectionName) {
        this.connectionName = connectionName;
    }

    @JsonProperty("isSSL")
    public boolean isSSL() {
        return isSSL;
    }

    public void setSSL(boolean isSSL) {
        this.isSSL = isSSL;
    }

    @Override
    public String toString() {
        return "CreateConnectionRequest{" +
                "region='" + region + '\'' +
                ", serverUrl='" + serverUrl + '\'' +
                ", database='" + database + '\'' +
                ", username='" + username + '\'' +
                ", warehouse='" + warehouse + '\'' +
                ", schema='" + schema + '\'' +
                ", environment='" + environment + '\'' +
                ", connectionName='" + connectionName + '\'' +
                ", isSSL=" + isSSL +
                '}';
    }

    /**
     * Validate if this request has minimum required fields for UI-based connection
     */
    public boolean isValidForUIConnection() {
        return region != null && !region.trim().isEmpty() &&
               database != null && !database.trim().isEmpty() &&
               username != null && !username.trim().isEmpty();
    }

    /**
     * Validate if this request has all required fields for full connection
     */
    public boolean isValidForFullConnection() {
        return isValidForUIConnection() &&
               serverUrl != null && !serverUrl.trim().isEmpty() &&
               password != null && !password.trim().isEmpty();
    }
}
