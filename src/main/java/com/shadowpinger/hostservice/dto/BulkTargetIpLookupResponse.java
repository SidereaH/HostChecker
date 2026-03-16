package com.shadowpinger.hostservice.dto;

import java.util.List;

public record BulkTargetIpLookupResponse(
        int requestedTargets,
        int expandedTargets,
        List<TargetIpLookupResponse> results
) {
}
