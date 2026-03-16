package com.shadowpinger.hostservice.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record IpAddressAnalyticsView(
        String ip,
        String family,
        String subnet,
        String asn,
        String asnName,
        String preferredRegion,
        int preferredRegionPercent,
        long observationCount,
        Instant firstSeenAt,
        Instant lastSeenAt,
        Map<String, Long> countryDistribution,
        Map<String, Long> serviceDistribution,
        List<IpObservationView> observations
) {
}
