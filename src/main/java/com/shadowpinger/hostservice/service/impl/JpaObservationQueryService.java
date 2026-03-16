package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.dto.IpObservationView;
import com.shadowpinger.hostservice.dto.IpAddressAnalyticsView;
import com.shadowpinger.hostservice.dto.ProviderObservationView;
import com.shadowpinger.hostservice.dto.ResolveExecutionView;
import com.shadowpinger.hostservice.dto.SubnetDetailView;
import com.shadowpinger.hostservice.dto.SubnetAggregateView;
import com.shadowpinger.hostservice.dto.SubnetCountryStatView;
import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.persistence.repository.AsnSubnetRepository;
import com.shadowpinger.hostservice.persistence.repository.IpObservationRepository;
import com.shadowpinger.hostservice.persistence.repository.ResolveExecutionRepository;
import com.shadowpinger.hostservice.service.ObservationQueryService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class JpaObservationQueryService implements ObservationQueryService {

    private final AsnSubnetRepository asnSubnetRepository;
    private final IpObservationRepository ipObservationRepository;
    private final ResolveExecutionRepository resolveExecutionRepository;
    private final IpRegionProperties properties;

    public JpaObservationQueryService(AsnSubnetRepository asnSubnetRepository,
                                      IpObservationRepository ipObservationRepository,
                                      ResolveExecutionRepository resolveExecutionRepository,
                                      IpRegionProperties properties) {
        this.asnSubnetRepository = asnSubnetRepository;
        this.ipObservationRepository = ipObservationRepository;
        this.resolveExecutionRepository = resolveExecutionRepository;
        this.properties = properties;
    }

    @Override
    public List<SubnetAggregateView> getSubnetAggregates() {
        return mapSubnetAggregates(asnSubnetRepository.findAll());
    }

    @Override
    public List<SubnetAggregateView> searchSubnetAggregates(String asn, String subnet, String ip) {
        return mapSubnetAggregates(selectSubnetEntities(asn, subnet, ip));
    }

    @Override
    public List<IpObservationView> getRecentObservations() {
        return mapObservations(ipObservationRepository.findAll());
    }

    @Override
    public List<IpObservationView> searchObservations(String asn, String subnet, String ip) {
        return mapObservations(selectObservationEntities(asn, subnet, ip));
    }

    @Override
    public List<ResolveExecutionView> getResolveHistory() {
        return mapResolveHistory(resolveExecutionRepository.findAll());
    }

    @Override
    public List<ResolveExecutionView> searchResolveHistory(String asn, String subnet) {
        String normalizedAsn = normalize(asn);
        String normalizedSubnet = normalize(subnet);
        return mapResolveHistory(resolveExecutionRepository.findAll().stream()
                .filter(entity -> normalizedAsn == null || containsIgnoreCase(entity.getAsn(), normalizedAsn))
                .filter(entity -> normalizedSubnet == null || entity.getObservations().stream()
                        .map(com.shadowpinger.hostservice.persistence.entity.IpObservationEntity::getSubnet)
                        .anyMatch(value -> containsIgnoreCase(value, normalizedSubnet)))
                .toList());
    }

    private List<ResolveExecutionView> mapResolveHistory(List<com.shadowpinger.hostservice.persistence.entity.ResolveExecutionEntity> entities) {
        return entities.stream()
                .sorted(Comparator.comparing(com.shadowpinger.hostservice.persistence.entity.ResolveExecutionEntity::getExecutedAt).reversed())
                .map(entity -> new ResolveExecutionView(
                        entity.getId(),
                        entity.getExecutedAt(),
                        entity.getRequestGroup(),
                        entity.getResolvedIpv4(),
                        preferredRegion(entity.getObservations().stream()
                                .filter(item -> equalsValue(item.getIp(), entity.getResolvedIpv4()))
                                .toList()),
                        entity.getResolvedIpv6(),
                        preferredRegion(entity.getObservations().stream()
                                .filter(item -> equalsValue(item.getIp(), entity.getResolvedIpv6()))
                                .toList()),
                        entity.getAsn(),
                        entity.getAsnName(),
                        entity.isDegraded(),
                        entity.getTimeoutSeconds(),
                        entity.getObservations().stream().map(com.shadowpinger.hostservice.persistence.entity.IpObservationEntity::getSubnet).distinct().toList()
                ))
                .toList();
    }

    @Override
    public SubnetDetailView getSubnetDetail(String asn, String subnet) {
        com.shadowpinger.hostservice.persistence.entity.AsnSubnetEntity entity = asnSubnetRepository
                .findByAsnAndSubnetContainingIgnoreCase(asn, subnet)
                .stream()
                .findFirst()
                .orElseThrow(() -> new com.shadowpinger.hostservice.exception.BadRequestException("Subnet not found for ASN/subnet filter"));
        SubnetAggregateView subnetView = mapSubnetAggregates(List.of(entity)).getFirst();
        List<IpObservationView> observations = mapObservations(ipObservationRepository.findByAsnSubnet_AsnContainingIgnoreCaseAndSubnetContainingIgnoreCase(asn, subnet));
        Map<String, Long> serviceDistribution = observations.stream()
                .flatMap(item -> item.providers().stream())
                .collect(Collectors.groupingBy(ProviderObservationView::service, java.util.LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> countryDistribution = observations.stream()
                .flatMap(item -> item.providers().stream())
                .filter(item -> item.countryCode() != null)
                .collect(Collectors.groupingBy(ProviderObservationView::countryCode, java.util.LinkedHashMap::new, Collectors.counting()));
        return new SubnetDetailView(subnetView, observations, serviceDistribution, countryDistribution);
    }

    @Override
    public IpAddressAnalyticsView getIpAnalytics(String ip) {
        String normalizedIp = normalize(ip);
        if (normalizedIp == null) {
            throw new com.shadowpinger.hostservice.exception.BadRequestException("IP is required");
        }
        List<com.shadowpinger.hostservice.persistence.entity.IpObservationEntity> entities = ipObservationRepository.findByIpContainingIgnoreCase(normalizedIp).stream()
                .filter(item -> equalsValue(item.getIp(), normalizedIp))
                .sorted(Comparator.comparing(com.shadowpinger.hostservice.persistence.entity.IpObservationEntity::getResolvedAt).reversed())
                .toList();
        if (entities.isEmpty()) {
            throw new com.shadowpinger.hostservice.exception.BadRequestException("IP not found");
        }
        List<IpObservationView> observations = mapObservations(entities);
        var first = entities.getFirst();
        Map<String, Long> countryDistribution = observations.stream()
                .flatMap(item -> item.providers().stream())
                .filter(item -> item.countryCode() != null && !item.countryCode().isBlank())
                .collect(Collectors.groupingBy(ProviderObservationView::countryCode, java.util.LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> serviceDistribution = observations.stream()
                .flatMap(item -> item.providers().stream())
                .collect(Collectors.groupingBy(ProviderObservationView::service, java.util.LinkedHashMap::new, Collectors.counting()));
        return new IpAddressAnalyticsView(
                normalizedIp,
                first.getFamily().name(),
                first.getSubnet(),
                first.getAsnSubnet().getAsn(),
                first.getAsnSubnet().getAsnName(),
                preferredRegion(entities),
                preferredRegionPercent(entities),
                observations.size(),
                entities.stream().map(com.shadowpinger.hostservice.persistence.entity.IpObservationEntity::getResolvedAt).min(Comparator.naturalOrder()).orElse(null),
                entities.stream().map(com.shadowpinger.hostservice.persistence.entity.IpObservationEntity::getResolvedAt).max(Comparator.naturalOrder()).orElse(null),
                countryDistribution,
                serviceDistribution,
                observations
        );
    }

    private List<SubnetAggregateView> mapSubnetAggregates(List<com.shadowpinger.hostservice.persistence.entity.AsnSubnetEntity> entities) {
        return entities.stream()
                .sorted(Comparator.comparingLong(entity -> -entity.getObservationCount()))
                .map(entity -> new SubnetAggregateView(
                        entity.getId(),
                        entity.getAsn(),
                        entity.getAsnName(),
                        entity.getSubnet(),
                        entity.getFamily().name(),
                        entity.getObservationCount(),
                        entity.getFirstSeenAt(),
                        entity.getLastSeenAt(),
                        preferredRegionPercentFromCounts(entity.getCountryStats().stream()
                                .collect(Collectors.toMap(
                                        com.shadowpinger.hostservice.persistence.entity.SubnetCountryStatEntity::getCountryCode,
                                        com.shadowpinger.hostservice.persistence.entity.SubnetCountryStatEntity::getHitCount,
                                        Long::sum,
                                        java.util.LinkedHashMap::new))),
                        entity.getCountryStats().stream()
                                .sorted(Comparator.comparingLong(stat -> -stat.getHitCount()))
                                .map(stat -> new SubnetCountryStatView(stat.getCountryCode(), stat.getCountryName(), stat.getHitCount()))
                                .toList()
                ))
                .toList();
    }

    private List<IpObservationView> mapObservations(List<com.shadowpinger.hostservice.persistence.entity.IpObservationEntity> entities) {
        return entities.stream()
                .sorted(Comparator.comparing(IpObservationEntity -> IpObservationEntity.getResolvedAt(), Comparator.reverseOrder()))
                .map(entity -> new IpObservationView(
                        entity.getId(),
                        entity.getIp(),
                        entity.getSubnet(),
                        entity.getFamily().name(),
                        entity.getAsnSubnet().getAsn(),
                        entity.getAsnSubnet().getAsnName(),
                        preferredRegion(List.of(entity)),
                        preferredRegionPercent(List.of(entity)),
                        entity.getResolvedAt(),
                        entity.getRequestGroup(),
                        entity.getProviderObservations().stream()
                                .map(provider -> new ProviderObservationView(
                                        provider.getService(),
                                        provider.getGroupName(),
                                        provider.getCountryCode(),
                                        provider.getStatus(),
                                        provider.getError(),
                                        providerUrl(provider.getService(), entity.getIp())
                                ))
                                .toList()
                ))
                .toList();
    }

    private List<com.shadowpinger.hostservice.persistence.entity.AsnSubnetEntity> selectSubnetEntities(String asn, String subnet, String ip) {
        String normalizedAsn = normalize(asn);
        String normalizedSubnet = normalize(subnet);
        String normalizedIp = normalize(ip);
        if (normalizedIp != null) {
            return selectObservationEntities(normalizedAsn, normalizedSubnet, normalizedIp).stream()
                    .map(com.shadowpinger.hostservice.persistence.entity.IpObservationEntity::getAsnSubnet)
                    .distinct()
                    .sorted(Comparator.comparingLong(entity -> -entity.getObservationCount()))
                    .toList();
        }
        if (normalizedAsn != null && normalizedSubnet != null) {
            return asnSubnetRepository.findByAsnContainingIgnoreCaseAndSubnetContainingIgnoreCase(normalizedAsn, normalizedSubnet);
        }
        if (normalizedAsn != null) {
            return asnSubnetRepository.findByAsnContainingIgnoreCase(normalizedAsn);
        }
        if (normalizedSubnet != null) {
            return asnSubnetRepository.findBySubnetContainingIgnoreCase(normalizedSubnet);
        }
        return asnSubnetRepository.findAll();
    }

    private List<com.shadowpinger.hostservice.persistence.entity.IpObservationEntity> selectObservationEntities(String asn, String subnet, String ip) {
        String normalizedAsn = normalize(asn);
        String normalizedSubnet = normalize(subnet);
        String normalizedIp = normalize(ip);
        if (normalizedAsn != null && normalizedSubnet != null && normalizedIp != null) {
            return ipObservationRepository.findByAsnSubnet_AsnContainingIgnoreCaseAndSubnetContainingIgnoreCaseAndIpContainingIgnoreCase(normalizedAsn, normalizedSubnet, normalizedIp);
        }
        if (normalizedAsn != null && normalizedIp != null) {
            return ipObservationRepository.findByAsnSubnet_AsnContainingIgnoreCaseAndIpContainingIgnoreCase(normalizedAsn, normalizedIp);
        }
        if (normalizedSubnet != null && normalizedIp != null) {
            return ipObservationRepository.findBySubnetContainingIgnoreCaseAndIpContainingIgnoreCase(normalizedSubnet, normalizedIp);
        }
        if (normalizedAsn != null && normalizedSubnet != null) {
            return ipObservationRepository.findByAsnSubnet_AsnContainingIgnoreCaseAndSubnetContainingIgnoreCase(normalizedAsn, normalizedSubnet);
        }
        if (normalizedIp != null) {
            return ipObservationRepository.findByIpContainingIgnoreCase(normalizedIp);
        }
        if (normalizedAsn != null) {
            return ipObservationRepository.findByAsnSubnet_AsnContainingIgnoreCase(normalizedAsn);
        }
        if (normalizedSubnet != null) {
            return ipObservationRepository.findBySubnetContainingIgnoreCase(normalizedSubnet);
        }
        return ipObservationRepository.findAll();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private boolean containsIgnoreCase(String source, String part) {
        return source != null && source.toLowerCase().contains(part.toLowerCase());
    }

    private boolean equalsValue(String left, String right) {
        return left != null && right != null && left.equalsIgnoreCase(right);
    }

    private String preferredRegion(List<com.shadowpinger.hostservice.persistence.entity.IpObservationEntity> entities) {
        return countryCounts(entities).entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private int preferredRegionPercent(List<com.shadowpinger.hostservice.persistence.entity.IpObservationEntity> entities) {
        return preferredRegionPercentFromCounts(countryCounts(entities));
    }

    private Map<String, Long> countryCounts(List<com.shadowpinger.hostservice.persistence.entity.IpObservationEntity> entities) {
        return entities.stream()
                .flatMap(item -> item.getProviderObservations().stream())
                .filter(item -> item.getCountryCode() != null && !item.getCountryCode().isBlank())
                .collect(Collectors.groupingBy(com.shadowpinger.hostservice.persistence.entity.ProviderObservationEntity::getCountryCode,
                        java.util.LinkedHashMap::new,
                        Collectors.counting()));
    }

    private int preferredRegionPercentFromCounts(Map<String, Long> countryCounts) {
        long total = countryCounts.values().stream().mapToLong(Long::longValue).sum();
        long topHits = countryCounts.values().stream().mapToLong(Long::longValue).max().orElse(0L);
        if (total == 0L || topHits == 0L) {
            return 0;
        }
        return (int) Math.round((topHits * 100.0) / total);
    }

    private String providerUrl(String service, String ip) {
        if (service == null || ip == null) {
            return null;
        }
        return properties.getProviders().values().stream()
                .filter(definition -> service.equalsIgnoreCase(definition.getService()))
                .map(definition -> resolveProviderUrl(definition, ip))
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String resolveProviderUrl(IpRegionProperties.ProviderDefinition definition, String ip) {
        if (definition.getPublicLookupUrl() != null && definition.getPublicLookupUrl().contains("{ip}")) {
            return definition.getPublicLookupUrl().replace("{ip}", ip);
        }
        if (definition.getMethod() == org.springframework.http.HttpMethod.GET
                && definition.getUrl() != null
                && definition.getUrl().contains("{ip}")) {
            return definition.getUrl().replace("{ip}", ip);
        }
        return null;
    }
}
