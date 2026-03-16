package com.shadowpinger.hostservice.dto;

import java.time.Instant;
import java.util.List;

public record SubnetAggregateView(
        Long id,
        String asn,
        String asnName,
        String subnet,
        String family,
        long observationCount,
        Instant firstSeenAt,
        Instant lastSeenAt,
        int preferredRegionPercent,
        List<SubnetCountryStatView> countryStats
) {
}
