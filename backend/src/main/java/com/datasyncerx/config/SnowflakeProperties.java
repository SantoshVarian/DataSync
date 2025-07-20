package com.datasyncerx.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for Snowflake database connections.
 * Properties are loaded from application-{profile}.properties files.
 */
@ConfigurationProperties(prefix = "snowflake")
public class SnowflakeProperties {

    private String url;
    private String username;
    private String password;
    private String role;
    private String schema;
    private int maxPoolSize = 10;
    private int minIdle = 2;

    // Getters and Setters
    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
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

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }

    public int getMaxPoolSize() {
        return maxPoolSize;
    }

    public void setMaxPoolSize(int maxPoolSize) {
        this.maxPoolSize = maxPoolSize;
    }

    public int getMinIdle() {
        return minIdle;
    }

    public void setMinIdle(int minIdle) {
        this.minIdle = minIdle;
    }

    @Override
    public String toString() {
        return String.format("SnowflakeProperties{url='%s', username='%s', role='%s', schema='%s', maxPoolSize=%d, minIdle=%d}", 
                url, username, role, schema, maxPoolSize, minIdle);
    }
}
