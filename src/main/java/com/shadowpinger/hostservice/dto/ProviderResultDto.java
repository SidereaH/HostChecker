package com.shadowpinger.hostservice.dto;

public record ProviderResultDto(
        String service,
        String group,
        String ipv4,
        String ipv6,
        String status,
        String error,
        String rawResponse
) {
}
