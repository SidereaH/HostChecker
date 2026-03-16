package com.shadowpinger.hostservice.dto;

import java.time.Instant;

public record AsnScanProbeView(
        Long id,
        String subnet,
        String sampleIp,
        String family,
        boolean reachable,
        String status,
        String error,
        Long resolveExecutionId,
        String observedAsn,
        String observedAsnName,
        Instant completedAt
) {
}
