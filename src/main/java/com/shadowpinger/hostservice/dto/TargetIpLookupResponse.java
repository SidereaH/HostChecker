package com.shadowpinger.hostservice.dto;

import java.util.Map;

public record TargetIpLookupResponse(
        String targetIp,
        String targetFamily,
        String subnet,
        String ipv4,
        String ipv6,
        String asn,
        String asnName,
        ProviderResultGroupsDto results,
        ResolutionStatsDto stats,
        Map<String, Object> metadata
) {
}
