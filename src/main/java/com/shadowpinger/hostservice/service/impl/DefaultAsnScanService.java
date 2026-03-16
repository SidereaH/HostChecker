package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.dto.AsnScanExecutionView;
import com.shadowpinger.hostservice.dto.AsnScanProbeView;
import com.shadowpinger.hostservice.dto.AsnScanRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.persistence.entity.AsnScanExecutionEntity;
import com.shadowpinger.hostservice.persistence.entity.AsnScanProbeEntity;
import com.shadowpinger.hostservice.persistence.repository.AsnScanExecutionRepository;
import com.shadowpinger.hostservice.persistence.repository.ResolveExecutionRepository;
import com.shadowpinger.hostservice.service.AsnScanService;
import com.shadowpinger.hostservice.service.AsnPrefixDiscoveryService;
import com.shadowpinger.hostservice.service.IpRegionResolveService;
import com.shadowpinger.hostservice.service.ReachabilityService;
import com.shadowpinger.hostservice.util.SubnetProbeSelector;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class DefaultAsnScanService implements AsnScanService {

    private final AsnPrefixDiscoveryService asnPrefixDiscoveryService;
    private final IpRegionResolveService resolveService;
    private final ReachabilityService reachabilityService;
    private final SubnetProbeSelector subnetProbeSelector;
    private final AsnScanExecutionRepository asnScanExecutionRepository;
    private final ResolveExecutionRepository resolveExecutionRepository;

    public DefaultAsnScanService(AsnPrefixDiscoveryService asnPrefixDiscoveryService,
                                 IpRegionResolveService resolveService,
                                 ReachabilityService reachabilityService,
                                 SubnetProbeSelector subnetProbeSelector,
                                 AsnScanExecutionRepository asnScanExecutionRepository,
                                 ResolveExecutionRepository resolveExecutionRepository) {
        this.asnPrefixDiscoveryService = asnPrefixDiscoveryService;
        this.resolveService = resolveService;
        this.reachabilityService = reachabilityService;
        this.subnetProbeSelector = subnetProbeSelector;
        this.asnScanExecutionRepository = asnScanExecutionRepository;
        this.resolveExecutionRepository = resolveExecutionRepository;
    }

    @Override
    public Mono<AsnScanExecutionView> scan(AsnScanRequest request) {
        return asnPrefixDiscoveryService.findPrefixes(request.asn(), request.maxPrefixes())
                .flatMap(prefixes -> Mono.fromCallable(() -> runScan(request, prefixes)).subscribeOn(Schedulers.boundedElastic()));
    }

    @Override
    public List<AsnScanExecutionView> getRecentScans() {
        return asnScanExecutionRepository.findAllByOrderByStartedAtDesc().stream()
                .map(this::toView)
                .toList();
    }

    @Override
    public AsnScanExecutionView getScan(Long id) {
        return asnScanExecutionRepository.findWithProbesById(id)
                .map(this::toView)
                .orElseThrow(() -> new com.shadowpinger.hostservice.exception.BadRequestException("ASN scan not found"));
    }

    private AsnScanExecutionView runScan(AsnScanRequest request, List<String> prefixes) {
        AsnScanExecutionEntity execution = new AsnScanExecutionEntity();
        execution.setAsn(request.asn());
        execution.setStatus("RUNNING");
        execution.setPrefixCount(prefixes.size());
        execution.setStartedAt(Instant.now());
        execution.setScannedCount(0);
        execution.setReachableCount(0);
        execution.setFailedCount(0);
        execution = asnScanExecutionRepository.save(execution);

        for (String prefix : prefixes) {
            scanPrefix(execution, request, prefix);
        }

        execution.setCompletedAt(Instant.now());
        execution.setStatus("COMPLETED");
        return toView(asnScanExecutionRepository.save(execution));
    }

    private void scanPrefix(AsnScanExecutionEntity execution, AsnScanRequest request, String prefix) {
        AsnScanProbeEntity probe = new AsnScanProbeEntity();
        probe.setScanExecution(execution);
        probe.setSubnet(prefix);
        probe.setFamily(prefix.contains(":") ? "IPV6" : "IPV4");
        String sampleIp = subnetProbeSelector.pickProbeIp(prefix).orElse(prefix);
        probe.setSampleIp(sampleIp);
        boolean reachable = reachabilityService.isReachable(sampleIp, request.pingTimeoutMillis());
        probe.setReachable(reachable);

        try {
            TargetIpLookupResponse response = resolveService.resolve(new TargetIpLookupRequest(
                    sampleIp,
                    request.group(),
                    request.timeoutSeconds(),
                    request.proxy(),
                    request.networkInterface(),
                    request.includeStats(),
                    request.includeAsn(),
                    request.includeRaw()
            )).block();
            probe.setStatus("SCANNED");
            probe.setObservedAsn(response == null ? null : response.asn());
            probe.setObservedAsnName(response == null ? null : response.asnName());
            probe.setCompletedAt(Instant.now());
            probe.setResolveExecutionId(findLatestResolveExecutionId(sampleIp));
            if (response != null && response.asnName() != null && (execution.getAsnName() == null || execution.getAsnName().isBlank())) {
                execution.setAsnName(response.asnName());
            }
        } catch (Exception exception) {
            probe.setStatus("FAILED");
            probe.setError(exception.getMessage());
            probe.setCompletedAt(Instant.now());
            execution.setFailedCount(execution.getFailedCount() + 1);
        }

        execution.getProbes().add(probe);
        execution.setScannedCount(execution.getScannedCount() + 1);
        if (reachable) {
            execution.setReachableCount(execution.getReachableCount() + 1);
        }
        asnScanExecutionRepository.save(execution);
    }

    private Long findLatestResolveExecutionId(String ip) {
        return resolveExecutionRepository.findAll().stream()
                .filter(entity -> ip.equals(entity.getResolvedIpv4()) || ip.equals(entity.getResolvedIpv6()))
                .max(Comparator.comparing(com.shadowpinger.hostservice.persistence.entity.ResolveExecutionEntity::getExecutedAt))
                .map(com.shadowpinger.hostservice.persistence.entity.ResolveExecutionEntity::getId)
                .orElse(null);
    }

    private AsnScanExecutionView toView(AsnScanExecutionEntity entity) {
        List<AsnScanProbeView> probes = new ArrayList<>(entity.getProbes().stream()
                .sorted(Comparator.comparing(AsnScanProbeEntity::getCompletedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(item -> new AsnScanProbeView(
                        item.getId(),
                        item.getSubnet(),
                        item.getSampleIp(),
                        item.getFamily(),
                        item.isReachable(),
                        item.getStatus(),
                        item.getError(),
                        item.getResolveExecutionId(),
                        item.getObservedAsn(),
                        item.getObservedAsnName(),
                        item.getCompletedAt()
                ))
                .toList());
        return new AsnScanExecutionView(
                entity.getId(),
                entity.getAsn(),
                entity.getAsnName(),
                entity.getStatus(),
                entity.getPrefixCount(),
                entity.getScannedCount(),
                entity.getReachableCount(),
                entity.getFailedCount(),
                entity.getStartedAt(),
                entity.getCompletedAt(),
                probes
        );
    }
}
