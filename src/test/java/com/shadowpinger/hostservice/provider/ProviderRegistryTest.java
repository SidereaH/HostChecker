package com.shadowpinger.hostservice.provider;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.model.ProviderRequestContext;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProviderRegistryTest {

    @Test
    void shouldFilterSortAndResolveStrategies() {
        IpRegionProperties properties = new IpRegionProperties();
        properties.setProviders(Map.of(
                "B", definition("B", ProviderGroup.CUSTOM, 2, true, null, true),
                "A", definition("A", ProviderGroup.CUSTOM, 1, true, "customBean", true),
                "C", definition("C", ProviderGroup.PRIMARY, 3, false, null, true),
                "D", definition("D", ProviderGroup.CUSTOM, 4, true, null, false)
        ));

        GeoIpProvider generic = provider("generic");
        GeoIpProvider custom = provider("customBean");

        ProviderRegistry registry = new ProviderRegistry(properties, List.of(generic, custom));

        assertThat(registry.providersForGroup(ProviderGroup.CUSTOM))
                .extracting(IpRegionProperties.ProviderDefinition::getService)
                .containsExactly("A", "B");
        assertThat(registry.providersForGroup(ProviderGroup.ALL)).hasSize(2);
        assertThat(registry.resolveStrategy(properties.getProviders().get("A"))).isSameAs(custom);
        assertThat(registry.resolveStrategy(properties.getProviders().get("B"))).isSameAs(generic);
        assertThat(registry.definition("A")).isPresent();
    }

    private static IpRegionProperties.ProviderDefinition definition(String service, ProviderGroup group, int order, boolean enabled, String bean, boolean targetAware) {
        IpRegionProperties.ProviderDefinition definition = new IpRegionProperties.ProviderDefinition();
        definition.setService(service);
        definition.setGroup(group);
        definition.setOrder(order);
        definition.setEnabled(enabled);
        definition.setTargetAware(targetAware);
        definition.setCustomProviderBean(bean);
        return definition;
    }

    private static GeoIpProvider provider(String key) {
        return new GeoIpProvider() {
            @Override
            public String providerKey() {
                return key;
            }

            @Override
            public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition, com.shadowpinger.hostservice.model.AddressFamily family, String ip, ProviderRequestContext context) {
                throw new UnsupportedOperationException();
            }
        };
    }
}
