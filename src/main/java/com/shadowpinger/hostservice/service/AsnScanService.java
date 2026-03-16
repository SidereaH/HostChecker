package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.dto.AsnScanExecutionView;
import com.shadowpinger.hostservice.dto.AsnScanRequest;
import reactor.core.publisher.Mono;

import java.util.List;

public interface AsnScanService {

    Mono<AsnScanExecutionView> scan(AsnScanRequest request);

    List<AsnScanExecutionView> getRecentScans();

    AsnScanExecutionView getScan(Long id);
}
