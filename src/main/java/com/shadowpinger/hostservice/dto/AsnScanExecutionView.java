package com.shadowpinger.hostservice.dto;

import java.time.Instant;
import java.util.List;

public record AsnScanExecutionView(
        Long id,
        String asn,
        String asnName,
        String status,
        int prefixCount,
        int scannedCount,
        int reachableCount,
        int failedCount,
        Instant startedAt,
        Instant completedAt,
        List<AsnScanProbeView> probes
) {
}
