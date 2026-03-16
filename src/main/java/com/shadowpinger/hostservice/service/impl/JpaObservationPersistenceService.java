package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.dto.ProviderResultDto;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.model.AddressFamilySummary;
import com.shadowpinger.hostservice.model.AsnInfo;
import com.shadowpinger.hostservice.model.ProviderResult;
import com.shadowpinger.hostservice.persistence.entity.AsnSubnetEntity;
import com.shadowpinger.hostservice.persistence.entity.IpObservationEntity;
import com.shadowpinger.hostservice.persistence.entity.ProviderObservationEntity;
import com.shadowpinger.hostservice.persistence.entity.ResolveExecutionEntity;
import com.shadowpinger.hostservice.persistence.entity.SubnetCountryStatEntity;
import com.shadowpinger.hostservice.persistence.repository.AsnSubnetRepository;
import com.shadowpinger.hostservice.persistence.repository.IpObservationRepository;
import com.shadowpinger.hostservice.persistence.repository.ResolveExecutionRepository;
import com.shadowpinger.hostservice.service.ObservationPersistenceService;
import com.shadowpinger.hostservice.util.SubnetCalculator;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class JpaObservationPersistenceService implements ObservationPersistenceService {

    private static final Pattern COUNTRY_CODE = Pattern.compile("^[A-Z]{2}$");

    private final AsnSubnetRepository asnSubnetRepository;
    private final IpObservationRepository ipObservationRepository;
    private final ResolveExecutionRepository resolveExecutionRepository;
    private final SubnetCalculator subnetCalculator;

    public JpaObservationPersistenceService(AsnSubnetRepository asnSubnetRepository,
                                            IpObservationRepository ipObservationRepository,
                                            ResolveExecutionRepository resolveExecutionRepository,
                                            SubnetCalculator subnetCalculator) {
        this.asnSubnetRepository = asnSubnetRepository;
        this.ipObservationRepository = ipObservationRepository;
        this.resolveExecutionRepository = resolveExecutionRepository;
        this.subnetCalculator = subnetCalculator;
    }

    @Override
    @Transactional
    public Long persistResolution(TargetIpLookupRequest request,
                                  TargetIpLookupResponse response,
                                  AsnInfo asnInfo,
                                  List<ProviderResult> providerResults,
                                  Instant resolvedAt) {
        if (asnInfo == null || asnInfo.asn() == null || asnInfo.asn().isBlank()) {
            return null;
        }
        ResolveExecutionEntity execution = createExecution(request, response, asnInfo, resolvedAt);
        ResolveExecutionEntity savedExecution = resolveExecutionRepository.save(execution);
        persistForIp(savedExecution, response.ipv4(), AddressFamilySummary.IPV4, request, asnInfo, providerResults, resolvedAt);
        persistForIp(savedExecution, response.ipv6(), AddressFamilySummary.IPV6, request, asnInfo, providerResults, resolvedAt);
        return savedExecution.getId();
    }

    private void persistForIp(ResolveExecutionEntity execution,
                              String ip,
                              AddressFamilySummary family,
                              TargetIpLookupRequest request,
                              AsnInfo asnInfo,
                              List<ProviderResult> providerResults,
                              Instant resolvedAt) {
        Optional<String> subnetOptional = subnetCalculator.toSubnet(ip, family);
        if (ip == null || subnetOptional.isEmpty()) {
            return;
        }
        String subnet = subnetOptional.get();
        AsnSubnetEntity aggregate = asnSubnetRepository.findByAsnAndSubnetAndFamily(asnInfo.asn(), subnet, family)
                .orElseGet(() -> createAggregate(asnInfo, subnet, family, resolvedAt));

        aggregate.setAsnName(asnInfo.asnName() == null ? "" : asnInfo.asnName());
        aggregate.setObservationCount(aggregate.getObservationCount() + 1);
        aggregate.setLastSeenAt(resolvedAt);
        refreshCountryStats(aggregate, providerResults, family);
        AsnSubnetEntity savedAggregate = asnSubnetRepository.save(aggregate);

        IpObservationEntity observation = new IpObservationEntity();
        observation.setAsnSubnet(savedAggregate);
        observation.setResolveExecution(execution);
        observation.setIp(ip);
        observation.setSubnet(subnet);
        observation.setFamily(family);
        observation.setResolvedAt(resolvedAt);
        observation.setRequestGroup(request.group().name());
        observation.setProxy(request.proxy());
        observation.setNetworkInterface(request.networkInterface());
        observation.getProviderObservations().addAll(toProviderObservations(observation, providerResults, family));
        ipObservationRepository.save(observation);
    }

    private ResolveExecutionEntity createExecution(TargetIpLookupRequest request,
                                                   TargetIpLookupResponse response,
                                                   AsnInfo asnInfo,
                                                   Instant resolvedAt) {
        ResolveExecutionEntity entity = new ResolveExecutionEntity();
        entity.setExecutedAt(resolvedAt);
        entity.setRequestGroup(request.group().name());
        entity.setIpV4Only("IPV4".equals(response.targetFamily()));
        entity.setIpV6Only("IPV6".equals(response.targetFamily()));
        entity.setTimeoutSeconds(request.timeoutSeconds());
        entity.setRequestIpv4("IPV4".equals(response.targetFamily()) ? request.targetIp() : null);
        entity.setRequestIpv6("IPV6".equals(response.targetFamily()) ? request.targetIp() : null);
        entity.setResolvedIpv4(response.ipv4());
        entity.setResolvedIpv6(response.ipv6());
        entity.setAsn(asnInfo.asn());
        entity.setAsnName(asnInfo.asnName());
        entity.setProxy(request.proxy());
        entity.setNetworkInterface(request.networkInterface());
        entity.setIncludeStats(request.includeStats());
        entity.setIncludeAsn(request.includeAsn());
        entity.setIncludeRaw(request.includeRaw());
        entity.setDegraded(Boolean.TRUE.equals(response.metadata().get("degraded")));
        return entity;
    }

    private AsnSubnetEntity createAggregate(AsnInfo asnInfo, String subnet, AddressFamilySummary family, Instant resolvedAt) {
        AsnSubnetEntity entity = new AsnSubnetEntity();
        entity.setAsn(asnInfo.asn());
        entity.setAsnName(asnInfo.asnName() == null ? "" : asnInfo.asnName());
        entity.setSubnet(subnet);
        entity.setFamily(family);
        entity.setObservationCount(0);
        entity.setFirstSeenAt(resolvedAt);
        entity.setLastSeenAt(resolvedAt);
        return entity;
    }

    private void refreshCountryStats(AsnSubnetEntity aggregate, List<ProviderResult> providerResults, AddressFamilySummary family) {
        Map<String, Long> hits = providerResults.stream()
                .map(result -> family == AddressFamilySummary.IPV4 ? result.ipv4() : result.ipv6())
                .filter(this::isCountryCode)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        Map<String, SubnetCountryStatEntity> existing = aggregate.getCountryStats().stream()
                .collect(Collectors.toMap(SubnetCountryStatEntity::getCountryCode, Function.identity()));

        for (Map.Entry<String, Long> entry : hits.entrySet()) {
            SubnetCountryStatEntity stat = existing.get(entry.getKey());
            if (stat == null) {
                stat = new SubnetCountryStatEntity();
                stat.setAsnSubnet(aggregate);
                stat.setCountryCode(entry.getKey());
                stat.setCountryName(new Locale("", entry.getKey()).getDisplayCountry(Locale.ENGLISH));
                stat.setHitCount(entry.getValue());
                aggregate.getCountryStats().add(stat);
            } else {
                stat.setHitCount(stat.getHitCount() + entry.getValue());
            }
        }
    }

    private List<ProviderObservationEntity> toProviderObservations(IpObservationEntity observation,
                                                                   List<ProviderResult> providerResults,
                                                                   AddressFamilySummary family) {
        List<ProviderObservationEntity> result = new ArrayList<>();
        for (ProviderResult providerResult : providerResults) {
            ProviderObservationEntity entity = new ProviderObservationEntity();
            entity.setObservation(observation);
            entity.setService(providerResult.service());
            entity.setGroupName(providerResult.group().name());
            entity.setCountryCode(family == AddressFamilySummary.IPV4 ? providerResult.ipv4() : providerResult.ipv6());
            entity.setStatus(providerResult.status().name());
            entity.setError(providerResult.error());
            result.add(entity);
        }
        return result;
    }

    private boolean isCountryCode(String value) {
        return value != null && COUNTRY_CODE.matcher(value).matches();
    }
}
