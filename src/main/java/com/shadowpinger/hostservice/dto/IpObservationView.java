package com.shadowpinger.hostservice.dto;

import java.time.Instant;
import java.util.List;

public record IpObservationView(
        Long id,
        String ip,
        String subnet,
        String family,
        String asn,
        String asnName,
        String preferredRegion,
        int preferredRegionPercent,
        Instant resolvedAt,
        String requestGroup,
        List<ProviderObservationView> providers
) {
}
