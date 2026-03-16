package com.shadowpinger.hostservice.dto;

import com.shadowpinger.hostservice.model.ProviderGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AsnScanRequest(
        @NotBlank
        @Pattern(regexp = "^(AS)?\\d+$", message = "asn must be numeric or start with AS")
        String asn,
        ProviderGroup group,
        @Min(1) @Max(60) int timeoutSeconds,
        @Min(100) @Max(10000) int pingTimeoutMillis,
        @Min(1) @Max(512) int maxPrefixes,
        String proxy,
        String networkInterface,
        boolean includeStats,
        boolean includeAsn,
        boolean includeRaw
) {

    public AsnScanRequest {
        group = group == null ? ProviderGroup.ALL : group;
        timeoutSeconds = timeoutSeconds <= 0 ? 6 : timeoutSeconds;
        pingTimeoutMillis = pingTimeoutMillis <= 0 ? 1000 : pingTimeoutMillis;
        maxPrefixes = maxPrefixes <= 0 ? 64 : maxPrefixes;
        asn = asn == null ? null : asn.trim().toUpperCase();
        if (asn != null && !asn.startsWith("AS")) {
            asn = "AS" + asn;
        }
    }
}
