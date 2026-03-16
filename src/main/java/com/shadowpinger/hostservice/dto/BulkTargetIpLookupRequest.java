package com.shadowpinger.hostservice.dto;

import com.shadowpinger.hostservice.model.ProviderGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BulkTargetIpLookupRequest(
        @NotEmpty
        List<String> targets,
        ProviderGroup group,
        @Min(1) @Max(60) int timeoutSeconds,
        String proxy,
        String networkInterface,
        boolean includeStats,
        boolean includeAsn,
        boolean includeRaw
) {

    public BulkTargetIpLookupRequest {
        group = group == null ? ProviderGroup.ALL : group;
        timeoutSeconds = timeoutSeconds <= 0 ? 6 : timeoutSeconds;
    }
}
