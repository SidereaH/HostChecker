package com.shadowpinger.hostservice.dto;

public class AdminAsnScanForm {

    private String asn;
    private String group = "ALL";
    private int timeoutSeconds = 6;
    private int pingTimeoutMillis = 1000;
    private int maxPrefixes = 64;
    private String proxy;
    private String networkInterface;
    private boolean includeStats = true;
    private boolean includeAsn = true;
    private boolean includeRaw;

    public String getAsn() {
        return asn;
    }

    public void setAsn(String asn) {
        this.asn = asn;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public int getPingTimeoutMillis() {
        return pingTimeoutMillis;
    }

    public void setPingTimeoutMillis(int pingTimeoutMillis) {
        this.pingTimeoutMillis = pingTimeoutMillis;
    }

    public int getMaxPrefixes() {
        return maxPrefixes;
    }

    public void setMaxPrefixes(int maxPrefixes) {
        this.maxPrefixes = maxPrefixes;
    }

    public String getProxy() {
        return proxy;
    }

    public void setProxy(String proxy) {
        this.proxy = proxy;
    }

    public String getNetworkInterface() {
        return networkInterface;
    }

    public void setNetworkInterface(String networkInterface) {
        this.networkInterface = networkInterface;
    }

    public boolean isIncludeStats() {
        return includeStats;
    }

    public void setIncludeStats(boolean includeStats) {
        this.includeStats = includeStats;
    }

    public boolean isIncludeAsn() {
        return includeAsn;
    }

    public void setIncludeAsn(boolean includeAsn) {
        this.includeAsn = includeAsn;
    }

    public boolean isIncludeRaw() {
        return includeRaw;
    }

    public void setIncludeRaw(boolean includeRaw) {
        this.includeRaw = includeRaw;
    }
}
