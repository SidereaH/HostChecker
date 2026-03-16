package com.shadowpinger.hostservice.model;

public enum ProviderGroup {
    ALL,
    PRIMARY,
    CUSTOM,
    CDN;

    public boolean matches(ProviderGroup group) {
        return this == ALL || this == group;
    }
}
