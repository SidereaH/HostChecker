package com.shadowpinger.hostservice.model;

public record ProviderResult(
        String service,
        ProviderGroup group,
        String ipv4,
        String ipv6,
        LookupStatus status,
        String error,
        String rawResponse
) {
}
