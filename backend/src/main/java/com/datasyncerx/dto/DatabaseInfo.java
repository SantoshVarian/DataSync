package com.datasyncerx.dto;

public class DatabaseInfo {
    private String name;
    private String type;
    private String size;
    private Integer tables;
    private String status;

    public DatabaseInfo() {}

    public DatabaseInfo(String name, String type, String size, Integer tables, String status) {
        this.name = name;
        this.type = type;
        this.size = size;
        this.tables = tables;
        this.status = status;
    }

    // Getters and Setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public Integer getTables() {
        return tables;
    }

    public void setTables(Integer tables) {
        this.tables = tables;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
