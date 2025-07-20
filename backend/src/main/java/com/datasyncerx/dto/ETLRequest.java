package com.datasyncerx.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * DTO for ETL execution requests
 * Used for triggering ETL processes with dynamic connections
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ETLRequest {

    private String connectionId;
    private String sourceTable;
    private String targetTable;
    private String transformationQuery;
    private String scheduleCron;
    private boolean immediate = true;

    // Default constructor
    public ETLRequest() {
    }

    // Constructor for immediate ETL execution
    public ETLRequest(String connectionId, String sourceTable, String targetTable) {
        this.connectionId = connectionId;
        this.sourceTable = sourceTable;
        this.targetTable = targetTable;
        this.immediate = true;
    }

    // Full constructor
    public ETLRequest(String connectionId, String sourceTable, String targetTable, 
                     String transformationQuery, String scheduleCron, boolean immediate) {
        this.connectionId = connectionId;
        this.sourceTable = sourceTable;
        this.targetTable = targetTable;
        this.transformationQuery = transformationQuery;
        this.scheduleCron = scheduleCron;
        this.immediate = immediate;
    }

    // Getters and Setters
    public String getConnectionId() {
        return connectionId;
    }

    public void setConnectionId(String connectionId) {
        this.connectionId = connectionId;
    }

    public String getSourceTable() {
        return sourceTable;
    }

    public void setSourceTable(String sourceTable) {
        this.sourceTable = sourceTable;
    }

    public String getTargetTable() {
        return targetTable;
    }

    public void setTargetTable(String targetTable) {
        this.targetTable = targetTable;
    }

    public String getTransformationQuery() {
        return transformationQuery;
    }

    public void setTransformationQuery(String transformationQuery) {
        this.transformationQuery = transformationQuery;
    }

    public String getScheduleCron() {
        return scheduleCron;
    }

    public void setScheduleCron(String scheduleCron) {
        this.scheduleCron = scheduleCron;
    }

    public boolean isImmediate() {
        return immediate;
    }

    public void setImmediate(boolean immediate) {
        this.immediate = immediate;
    }

    @Override
    public String toString() {
        return "ETLRequest{" +
                "connectionId='" + connectionId + '\'' +
                ", sourceTable='" + sourceTable + '\'' +
                ", targetTable='" + targetTable + '\'' +
                ", transformationQuery='" + transformationQuery + '\'' +
                ", scheduleCron='" + scheduleCron + '\'' +
                ", immediate=" + immediate +
                '}';
    }

    /**
     * Validate if this request has minimum required fields
     */
    public boolean isValid() {
        return connectionId != null && !connectionId.trim().isEmpty() &&
               sourceTable != null && !sourceTable.trim().isEmpty() &&
               targetTable != null && !targetTable.trim().isEmpty();
    }
}
