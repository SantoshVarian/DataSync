package com.datasyncerx.dto;

public class ConnectionTestRequest {
    private String region;
    private String environment;

    public ConnectionTestRequest() {}

    public ConnectionTestRequest(String region) {
        this.region = region;
    }

    public ConnectionTestRequest(String region, String environment) {
        this.region = region;
        this.environment = environment;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getEnvironment() {
        return environment != null ? environment : region; // Fallback to region for backward compatibility
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }
}
