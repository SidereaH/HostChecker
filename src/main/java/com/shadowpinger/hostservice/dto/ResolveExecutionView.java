package com.shadowpinger.hostservice.dto;

import java.time.Instant;
import java.util.List;

public record ResolveExecutionView(
        Long id,
        Instant executedAt,
        String requestGroup,
        String resolvedIpv4,
        String resolvedIpv4PreferredRegion,
        String resolvedIpv6,
        String resolvedIpv6PreferredRegion,
        String asn,
        String asnName,
        boolean degraded,
        int timeoutSeconds,
        List<String> subnets
) {
}
