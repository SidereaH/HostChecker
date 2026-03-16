package com.shadowpinger.hostservice.dto;

import com.shadowpinger.hostservice.model.ProviderGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TargetIpLookupRequest(
        @NotBlank
        @Pattern(regexp = "^(((25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1?\\d?\\d)|[0-9a-fA-F:]+)$",
                message = "targetIp must be a valid IPv4 or IPv6 address")
        String targetIp,
        ProviderGroup group,
        @Min(1) @Max(60) int timeoutSeconds,
        String proxy,
        String networkInterface,
        boolean includeStats,
        boolean includeAsn,
        boolean includeRaw
) {

    public TargetIpLookupRequest {
        group = group == null ? ProviderGroup.ALL : group;
        timeoutSeconds = timeoutSeconds <= 0 ? 6 : timeoutSeconds;
    }
}
