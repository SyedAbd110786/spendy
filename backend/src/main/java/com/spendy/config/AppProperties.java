package com.spendy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String jwtSecret;
    private int jwtTtlMinutes = 15;
    private int refreshTtlDays = 7;
    private String cookieName = "__Host-spendy_rt";
    private int rateLimitAttempts = 5;
    private int rateLimitWindowMinutes = 15;
    private String corsOrigins;
    private boolean seedDemoData;

    public String getJwtSecret() { return jwtSecret; }
    public void setJwtSecret(String v) { this.jwtSecret = v; }
    public int getJwtTtlMinutes() { return jwtTtlMinutes; }
    public void setJwtTtlMinutes(int v) { this.jwtTtlMinutes = v; }
    public int getRefreshTtlDays() { return refreshTtlDays; }
    public void setRefreshTtlDays(int v) { this.refreshTtlDays = v; }
    public String getCookieName() { return cookieName; }
    public void setCookieName(String v) { this.cookieName = v; }
    public int getRateLimitAttempts() { return rateLimitAttempts; }
    public void setRateLimitAttempts(int v) { this.rateLimitAttempts = v; }
    public int getRateLimitWindowMinutes() { return rateLimitWindowMinutes; }
    public void setRateLimitWindowMinutes(int v) { this.rateLimitWindowMinutes = v; }
    public String getCorsOrigins() { return corsOrigins; }
    public void setCorsOrigins(String v) { this.corsOrigins = v; }
    public boolean isSeedDemoData() { return seedDemoData; }
    public void setSeedDemoData(boolean v) { this.seedDemoData = v; }
}
