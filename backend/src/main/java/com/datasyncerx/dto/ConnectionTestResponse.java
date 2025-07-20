package com.datasyncerx.dto;

public class ConnectionTestResponse {
    private boolean success;
    private String region;
    private long durationMs;
    private String message;

    public ConnectionTestResponse() {}

    public ConnectionTestResponse(boolean success, String region, long durationMs, String message) {
        this.success = success;
        this.region = region;
        this.durationMs = durationMs;
        this.message = message;
    }

    // Getters and Setters
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
