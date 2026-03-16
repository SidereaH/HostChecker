package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.model.AsnInfo;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.model.ProviderRequestContext;
import com.shadowpinger.hostservice.provider.GeoIpProvider;
import com.shadowpinger.hostservice.provider.ProviderRegistry;
import com.shadowpinger.hostservice.service.impl.DefaultIpRegionResolveService;
import com.shadowpinger.hostservice.service.impl.DefaultStatsCalculator;
import com.shadowpinger.hostservice.util.SubnetCalculator;
import org.mockito.Mockito;
import org.junit.jupiter.api.Test;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefaultIpRegionResolveServiceTest {

    @Test
    void shouldReturnPartialResultsWithoutFailingWholeRequest() {
        AsnLookupService asnLookupService = (ipv4, ipv6, request) -> reactor.core.publisher.Mono.just(
                new AsnInfo("12345", "Example ISP", "primary"));

        IpRegionProperties properties = new IpRegionProperties();
        IpRegionProperties.ProviderDefinition first = new IpRegionProperties.ProviderDefinition();
        first.setService("Google");
        first.setGroup(ProviderGroup.CUSTOM);
        first.setOrder(1);
        first.setTargetAware(true);
        first.setCustomProviderBean("googleProvider");
        IpRegionProperties.ProviderDefinition second = new IpRegionProperties.ProviderDefinition();
        second.setService("Netflix");
        second.setGroup(ProviderGroup.CUSTOM);
        second.setOrder(2);
        second.setTargetAware(true);
        properties.setProviders(Map.of("GOOGLE", first, "NETFLIX", second));

        GeoIpProvider generic = new GeoIpProvider() {
            @Override
            public String providerKey() {
                return "generic";
            }

            @Override
            public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition, com.shadowpinger.hostservice.model.AddressFamily family, String ip, ProviderRequestContext context) {
                return ProviderExecutionOutcome.na("timeout", null);
            }
        };
        GeoIpProvider google = new GeoIpProvider() {
            @Override
            public String providerKey() {
                return "googleProvider";
            }

            @Override
            public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition, com.shadowpinger.hostservice.model.AddressFamily family, String ip, ProviderRequestContext context) {
                return ProviderExecutionOutcome.success("US", "{\"country\":\"US\"}");
            }
        };

        ProviderRegistry registry = new ProviderRegistry(properties, List.of(generic, google));
        ObservationPersistenceService persistenceService = Mockito.mock(ObservationPersistenceService.class);
        var service = new DefaultIpRegionResolveService(asnLookupService, registry, new DefaultStatsCalculator(), persistenceService, new SubnetCalculator(properties));

        var response = service.resolve(new TargetIpLookupRequest("1.1.1.1", ProviderGroup.CUSTOM, 6, null, null, true, true, false))
                .block(Duration.ofSeconds(1));

        assertThat(response.results().custom()).hasSize(2);
        assertThat(response.results().custom().getFirst().status()).isEqualTo("SUCCESS");
        assertThat(response.results().custom().get(1).status()).isEqualTo("NA");
        assertThat(response.metadata()).containsEntry("degraded", true);
    }

    @Test
    void shouldOffloadBlockingResolutionFromReactiveCallerThread() {
        AsnLookupService asnLookupService = (ipv4, ipv6, request) -> reactor.core.publisher.Mono.just(
                new AsnInfo("12345", "Example ISP", "primary"));

        IpRegionProperties properties = new IpRegionProperties();
        IpRegionProperties.ProviderDefinition provider = new IpRegionProperties.ProviderDefinition();
        provider.setService("Google");
        provider.setGroup(ProviderGroup.CUSTOM);
        provider.setOrder(1);
        provider.setTargetAware(true);
        provider.setCustomProviderBean("googleProvider");
        properties.setProviders(Map.of("GOOGLE", provider));

        GeoIpProvider generic = new GeoIpProvider() {
            @Override
            public String providerKey() {
                return "generic";
            }

            @Override
            public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition, com.shadowpinger.hostservice.model.AddressFamily family, String ip, ProviderRequestContext context) {
                return ProviderExecutionOutcome.success("US", "{\"country\":\"US\"}");
            }
        };
        GeoIpProvider custom = new GeoIpProvider() {
            @Override
            public String providerKey() {
                return "googleProvider";
            }

            @Override
            public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition, com.shadowpinger.hostservice.model.AddressFamily family, String ip, ProviderRequestContext context) {
                return ProviderExecutionOutcome.success("US", "{\"country\":\"US\"}");
            }
        };

        ObservationPersistenceService persistenceService = Mockito.mock(ObservationPersistenceService.class);
        ProviderRegistry registry = new ProviderRegistry(properties, List.of(generic, custom));
        var service = new DefaultIpRegionResolveService(asnLookupService, registry, new DefaultStatsCalculator(), persistenceService, new SubnetCalculator(properties));

        StepVerifier.create(service.resolve(new TargetIpLookupRequest("1.1.1.1", ProviderGroup.CUSTOM, 6, null, null, true, true, false))
                        .subscribeOn(Schedulers.parallel()))
                .assertNext(response -> assertThat(response.asn()).isEqualTo("12345"))
                .verifyComplete();
    }
}
