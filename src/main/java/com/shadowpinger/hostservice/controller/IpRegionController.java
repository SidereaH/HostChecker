package com.shadowpinger.hostservice.controller;

import com.shadowpinger.hostservice.dto.BulkTargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.BulkTargetIpLookupResponse;
import com.shadowpinger.hostservice.dto.AsnScanExecutionView;
import com.shadowpinger.hostservice.dto.AsnScanRequest;
import com.shadowpinger.hostservice.dto.IpObservationView;
import com.shadowpinger.hostservice.dto.SubnetAggregateView;
import com.shadowpinger.hostservice.dto.SubnetCountryStatView;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.service.IpRegionResolveService;
import com.shadowpinger.hostservice.service.AsnScanService;
import com.shadowpinger.hostservice.service.ObservationQueryService;
import com.shadowpinger.hostservice.service.TargetExpansionService;
import com.shadowpinger.hostservice.util.HostingReportExcelBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/v1/ip-region")
@Tag(name = "IP Region")
public class IpRegionController {

    private final IpRegionResolveService resolveService;
    private final AsnScanService asnScanService;
    private final ObservationQueryService observationQueryService;
    private final TargetExpansionService targetExpansionService;
    private final HostingReportExcelBuilder hostingReportExcelBuilder;

    public IpRegionController(IpRegionResolveService resolveService,
                              AsnScanService asnScanService,
                              ObservationQueryService observationQueryService,
                              TargetExpansionService targetExpansionService,
                              HostingReportExcelBuilder hostingReportExcelBuilder) {
        this.resolveService = resolveService;
        this.asnScanService = asnScanService;
        this.observationQueryService = observationQueryService;
        this.targetExpansionService = targetExpansionService;
        this.hostingReportExcelBuilder = hostingReportExcelBuilder;
    }

    @PostMapping("/resolve")
    @Operation(summary = "Resolve a target IP geolocation by provider groups")
    public Mono<TargetIpLookupResponse> resolve(@Valid @RequestBody TargetIpLookupRequest request) {
        return resolveService.resolve(request);
    }

    @PostMapping("/resolve-bulk")
    @Operation(summary = "Resolve target IPs or CIDR ranges in bulk")
    public Mono<BulkTargetIpLookupResponse> resolveBulk(@Valid @RequestBody BulkTargetIpLookupRequest request) {
        List<String> expandedTargets = targetExpansionService.expand(request.targets());
        return Mono.fromCallable(() -> expandedTargets)
                .flatMapMany(reactor.core.publisher.Flux::fromIterable)
                .concatMap(target -> resolveService.resolve(new TargetIpLookupRequest(
                        target,
                        request.group(),
                        request.timeoutSeconds(),
                        request.proxy(),
                        request.networkInterface(),
                        request.includeStats(),
                        request.includeAsn(),
                        request.includeRaw()
                )))
                .collectList()
                .map(results -> new BulkTargetIpLookupResponse(request.targets().size(), expandedTargets.size(), results));
    }

    @PostMapping("/asn-scan")
    @Operation(summary = "Scan announced prefixes for an ASN and run one probe lookup per subnet")
    public Mono<AsnScanExecutionView> scanAsn(@Valid @RequestBody AsnScanRequest request) {
        return asnScanService.scan(request);
    }

    @GetMapping("/asn-scans")
    @Operation(summary = "List stored ASN scans")
    public Mono<List<AsnScanExecutionView>> getAsnScans() {
        return Mono.fromCallable(asnScanService::getRecentScans)
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/asn-scans/{id}")
    @Operation(summary = "Get ASN scan details")
    public Mono<AsnScanExecutionView> getAsnScan(@org.springframework.web.bind.annotation.PathVariable Long id) {
        return Mono.fromCallable(() -> asnScanService.getScan(id))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/subnets")
    @Operation(summary = "List ASN subnet aggregates")
    public Mono<java.util.List<SubnetAggregateView>> subnets(
            @RequestParam(required = false) String asn,
            @RequestParam(required = false) String subnet,
            @RequestParam(required = false) String ip) {
        return Mono.fromCallable(() -> observationQueryService.searchSubnetAggregates(asn, subnet, ip))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/subnets/search")
    @Operation(summary = "Search ASN subnet aggregates by ASN and/or subnet")
    public Mono<java.util.List<SubnetAggregateView>> searchSubnets(
            @RequestParam(required = false) String asn,
            @RequestParam(required = false) String subnet,
            @RequestParam(required = false) String ip) {
        return Mono.fromCallable(() -> observationQueryService.searchSubnetAggregates(asn, subnet, ip))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/observations")
    @Operation(summary = "List stored IP observations")
    public Mono<java.util.List<IpObservationView>> observations(
            @RequestParam(required = false) String asn,
            @RequestParam(required = false) String subnet,
            @RequestParam(required = false) String ip) {
        return Mono.fromCallable(() -> observationQueryService.searchObservations(asn, subnet, ip))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/observations/search")
    @Operation(summary = "Search stored IP observations by ASN and/or subnet")
    public Mono<java.util.List<IpObservationView>> searchObservations(
            @RequestParam(required = false) String asn,
            @RequestParam(required = false) String subnet,
            @RequestParam(required = false) String ip) {
        return Mono.fromCallable(() -> observationQueryService.searchObservations(asn, subnet, ip))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping(value = "/report.xlsx", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    @Operation(summary = "Download hosting check report in xlsx format")
    public Mono<ResponseEntity<byte[]>> downloadReport(
            @RequestParam(required = false) String asn,
            @RequestParam(required = false) String subnet,
            @RequestParam(required = false) String ip,
            @RequestParam(required = false) String country) {
        return Mono.fromCallable(() -> {
                    List<SubnetAggregateView> rows = observationQueryService.searchSubnetAggregates(asn, subnet, ip);
                    String normalizedCountry = normalize(country);
                    if (normalizedCountry != null) {
                        rows = rows.stream()
                                .filter(item -> item.countryStats().stream()
                                        .anyMatch(stat -> containsIgnoreCase(stat.countryCode(), normalizedCountry)
                                                || containsIgnoreCase(stat.countryName(), normalizedCountry)))
                                .toList();
                    }
                    byte[] body = hostingReportExcelBuilder.build(rows);
                    String fileName = "hosting-report-" + ZonedDateTime.now(ZoneOffset.UTC)
                            .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".xlsx";
                    return ResponseEntity.ok()
                            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                            .body(body);
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private boolean containsIgnoreCase(String source, String part) {
        return source != null && part != null && source.toLowerCase().contains(part.toLowerCase());
    }
}
