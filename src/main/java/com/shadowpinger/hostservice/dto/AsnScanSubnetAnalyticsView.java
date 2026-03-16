package com.shadowpinger.hostservice.dto;

public record AsnScanSubnetAnalyticsView(
        String subnet,
        String sampleIp,
        String family,
        boolean reachable,
        String status,
        String topCountry,
        int preferredRegionPercent,
        long countryHits,
        int distinctCountryCount,
        Long resolveExecutionId,
        String error
) {
}
