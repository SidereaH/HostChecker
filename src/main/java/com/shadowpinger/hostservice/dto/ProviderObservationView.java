package com.shadowpinger.hostservice.dto;

public record ProviderObservationView(
        String service,
        String group,
        String countryCode,
        String status,
        String error,
        String providerUrl
) {
}
