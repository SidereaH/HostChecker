package com.shadowpinger.hostservice.provider;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.ProviderGroup;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ProviderRegistry {

    private final IpRegionProperties properties;
    private final Map<String, GeoIpProvider> customProviders;
    private final GeoIpProvider genericProvider;

    public ProviderRegistry(IpRegionProperties properties, List<GeoIpProvider> providers) {
        this.properties = properties;
        this.customProviders = providers.stream()
                .filter(provider -> !"generic".equals(provider.providerKey()))
                .collect(Collectors.toMap(GeoIpProvider::providerKey, Function.identity()));
        this.genericProvider = providers.stream()
                .filter(provider -> "generic".equals(provider.providerKey()))
                .findFirst()
                .orElseThrow();
    }

    public List<IpRegionProperties.ProviderDefinition> providersForGroup(ProviderGroup group) {
        return properties.getProviders().values().stream()
                .filter(IpRegionProperties.ProviderDefinition::isEnabled)
                .filter(IpRegionProperties.ProviderDefinition::isTargetAware)
                .filter(definition -> group == ProviderGroup.ALL || definition.getGroup() == group)
                .sorted(Comparator.comparingInt(IpRegionProperties.ProviderDefinition::getOrder))
                .toList();
    }

    public GeoIpProvider resolveStrategy(IpRegionProperties.ProviderDefinition definition) {
        return Optional.ofNullable(definition.getCustomProviderBean())
                .map(customProviders::get)
                .orElse(genericProvider);
    }

    public Optional<IpRegionProperties.ProviderDefinition> definition(String id) {
        return Optional.ofNullable(properties.getProviders().get(id));
    }
}
