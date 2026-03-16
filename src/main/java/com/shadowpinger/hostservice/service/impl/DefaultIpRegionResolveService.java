package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.dto.ProviderResultDto;
import com.shadowpinger.hostservice.dto.ProviderResultGroupsDto;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.exception.BadRequestException;
import com.shadowpinger.hostservice.model.AddressFamilySummary;
import com.shadowpinger.hostservice.model.AsnInfo;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.model.ProviderRequestContext;
import com.shadowpinger.hostservice.model.ProviderResult;
import com.shadowpinger.hostservice.provider.GeoIpProvider;
import com.shadowpinger.hostservice.provider.ProviderRegistry;
import com.shadowpinger.hostservice.service.AsnLookupService;
import com.shadowpinger.hostservice.service.IpRegionResolveService;
import com.shadowpinger.hostservice.service.ObservationPersistenceService;
import com.shadowpinger.hostservice.service.StatsCalculator;
import com.shadowpinger.hostservice.util.SubnetCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DefaultIpRegionResolveService implements IpRegionResolveService {

    private static final Logger log = LoggerFactory.getLogger(DefaultIpRegionResolveService.class);

    private final AsnLookupService asnLookupService;
    private final ProviderRegistry providerRegistry;
    private final StatsCalculator statsCalculator;
    private final ObservationPersistenceService observationPersistenceService;
    private final SubnetCalculator subnetCalculator;

    public DefaultIpRegionResolveService(AsnLookupService asnLookupService,
                                         ProviderRegistry providerRegistry,
                                         StatsCalculator statsCalculator,
                                         ObservationPersistenceService observationPersistenceService,
                                         SubnetCalculator subnetCalculator) {
        this.asnLookupService = asnLookupService;
        this.providerRegistry = providerRegistry;
        this.statsCalculator = statsCalculator;
        this.observationPersistenceService = observationPersistenceService;
        this.subnetCalculator = subnetCalculator;
    }

    @Override
    public Mono<TargetIpLookupResponse> resolve(TargetIpLookupRequest request) {
        return Mono.fromCallable(() -> doResolve(request))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private TargetIpLookupResponse doResolve(TargetIpLookupRequest request) {
        validate(request);
        Instant startedAt = Instant.now();
        AddressFamilySummary family = request.targetIp().contains(":") ? AddressFamilySummary.IPV6 : AddressFamilySummary.IPV4;
        String ipv4 = family == AddressFamilySummary.IPV4 ? request.targetIp().trim() : null;
        String ipv6 = family == AddressFamilySummary.IPV6 ? request.targetIp().trim() : null;
        ProviderRequestContext context = new ProviderRequestContext(
                request,
                Duration.ofSeconds(request.timeoutSeconds()),
                ipv4,
                ipv6
        );
        List<ProviderResult> providerResults = executeProviders(request.group(), context);
        providerResults.forEach(result -> context.providerResults().put(result.service(), result));
        AsnInfo asnInfo = request.includeAsn()
                ? asnLookupService.resolve(ipv4, ipv6, request).block()
                : new AsnInfo(null, null, null);
        TargetIpLookupResponse response = toResponse(request, family, asnInfo, providerResults, startedAt, context);
        observationPersistenceService.persistResolution(request, response, asnInfo, providerResults, Instant.now());
        return response;
    }

    private List<ProviderResult> executeProviders(ProviderGroup group, ProviderRequestContext context) {
        return providerRegistry.providersForGroup(group).stream()
                .map(definition -> executeProvider(definition, context))
                .toList();
    }

    private ProviderResult executeProvider(com.shadowpinger.hostservice.config.IpRegionProperties.ProviderDefinition definition,
                                           ProviderRequestContext context) {
        GeoIpProvider provider = providerRegistry.resolveStrategy(definition);
        ProviderExecutionOutcome ipv4 = context.resolvedIpv4() != null
                ? provider.lookup(definition, com.shadowpinger.hostservice.model.AddressFamily.IPV4, context.resolvedIpv4(), context)
                : ProviderExecutionOutcome.na("skipped", null);
        ProviderExecutionOutcome ipv6 = context.resolvedIpv6() != null
                ? provider.lookup(definition, com.shadowpinger.hostservice.model.AddressFamily.IPV6, context.resolvedIpv6(), context)
                : ProviderExecutionOutcome.na("skipped", null);

        LookupStatus status = determineStatus(context, ipv4, ipv6);
        ProviderResult result = new ProviderResult(
                definition.getService(),
                definition.getGroup(),
                normalize(ipv4.value()),
                normalize(ipv6.value()),
                status,
                firstNonBlank(ipv4.error(), ipv6.error()),
                context.request().includeRaw() ? firstNonBlank(ipv4.rawResponse(), ipv6.rawResponse()) : null
        );
        context.providerResults().put(result.service(), result);
        log.info("provider_result service={} group={} status={} ipv4={} ipv6={} error={}",
                result.service(), result.group(), result.status(), result.ipv4(), result.ipv6(), result.error());
        return result;
    }

    private TargetIpLookupResponse toResponse(TargetIpLookupRequest request,
                                               AddressFamilySummary family,
                                               AsnInfo asnInfo,
                                               List<ProviderResult> providerResults,
                                               Instant startedAt,
                                               ProviderRequestContext context) {
        Map<ProviderGroup, List<ProviderResultDto>> grouped = new EnumMap<>(ProviderGroup.class);
        grouped.put(ProviderGroup.PRIMARY, providerResults.stream().filter(result -> result.group() == ProviderGroup.PRIMARY).map(this::toDto).toList());
        grouped.put(ProviderGroup.CUSTOM, providerResults.stream().filter(result -> result.group() == ProviderGroup.CUSTOM).map(this::toDto).toList());
        grouped.put(ProviderGroup.CDN, providerResults.stream().filter(result -> result.group() == ProviderGroup.CDN).map(this::toDto).toList());

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("group", request.group());
        metadata.put("timeoutSeconds", request.timeoutSeconds());
        metadata.put("includeRaw", request.includeRaw());
        metadata.put("startedAt", startedAt.toString());
        metadata.put("completedAt", Instant.now().toString());
        metadata.put("warnings", List.copyOf(context.warnings()));
        metadata.put("degraded", providerResults.stream().anyMatch(result -> result.status() != LookupStatus.SUCCESS));

        return new TargetIpLookupResponse(
                request.targetIp().trim(),
                family.name(),
                subnetCalculator.toSubnet(request.targetIp().trim(), family).orElse(null),
                context.resolvedIpv4(),
                context.resolvedIpv6(),
                asnInfo.asn(),
                asnInfo.asnName(),
                new ProviderResultGroupsDto(
                        grouped.get(ProviderGroup.PRIMARY),
                        grouped.get(ProviderGroup.CUSTOM),
                        grouped.get(ProviderGroup.CDN)
                ),
                request.includeStats() ? statsCalculator.calculate(providerResults) : null,
                metadata
        );
    }

    private ProviderResultDto toDto(ProviderResult result) {
        return new ProviderResultDto(
                result.service(),
                result.group().name().toLowerCase(),
                result.ipv4(),
                result.ipv6(),
                result.status().name(),
                result.error(),
                result.rawResponse()
        );
    }

    private LookupStatus mergeStatuses(LookupStatus first, LookupStatus second) {
        if (first == LookupStatus.SUCCESS && second == LookupStatus.SUCCESS) {
            return LookupStatus.SUCCESS;
        }
        if (first == LookupStatus.SUCCESS || second == LookupStatus.SUCCESS) {
            return LookupStatus.PARTIAL;
        }
        if (first == LookupStatus.ERROR || second == LookupStatus.ERROR) {
            return LookupStatus.ERROR;
        }
        return LookupStatus.NA;
    }

    private LookupStatus determineStatus(ProviderRequestContext context, ProviderExecutionOutcome ipv4, ProviderExecutionOutcome ipv6) {
        boolean ipv4Requested = context.resolvedIpv4() != null;
        boolean ipv6Requested = context.resolvedIpv6() != null;
        if (ipv4Requested && ipv6Requested) {
            return mergeStatuses(ipv4.status(), ipv6.status());
        }
        if (ipv4Requested) {
            return ipv4.status();
        }
        if (ipv6Requested) {
            return ipv6.status();
        }
        return LookupStatus.NA;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank() && !"skipped".equals(first)) {
            return first;
        }
        return second;
    }

    private void validate(TargetIpLookupRequest request) {
        if (request.targetIp() == null || request.targetIp().isBlank()) {
            throw new BadRequestException("targetIp is required");
        }
    }
}
