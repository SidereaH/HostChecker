package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.dto.ProviderResultGroupsDto;
import com.shadowpinger.hostservice.dto.ResolutionStatsDto;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.model.AsnInfo;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.model.ProviderResult;
import com.shadowpinger.hostservice.service.impl.JpaObservationPersistenceService;
import com.shadowpinger.hostservice.service.impl.JpaObservationQueryService;
import com.shadowpinger.hostservice.util.SubnetCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.url=jdbc:h2:mem:obs_query;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false"
})
@Import({
        SubnetCalculator.class,
        JpaObservationPersistenceService.class,
        JpaObservationQueryService.class,
        JpaObservationQueryServiceTest.PersistenceTestConfiguration.class
})
class JpaObservationQueryServiceTest {

    @Autowired
    private JpaObservationPersistenceService persistenceService;

    @Autowired
    private JpaObservationQueryService queryService;

    @Autowired
    private com.shadowpinger.hostservice.config.IpRegionProperties properties;

    @BeforeEach
    void setUp() {
        properties.getStorage().setIpv4PrefixLength(24);
        properties.getStorage().setIpv6PrefixLength(48);

        persist("64500", "Example ISP", "203.0.113.19", "2001:db8:abcd:12::1");
        persist("64501", "Another ISP", "198.51.100.7", "2001:db8:ffff:12::1");
    }

    @Test
    void shouldFilterSubnetAggregatesByAsnAndSubnet() {
        var byAsn = queryService.searchSubnetAggregates("64500", null, null);
        var byHostingName = queryService.searchSubnetAggregates("Another ISP", null, null);
        var bySubnet = queryService.searchSubnetAggregates(null, "198.51.100.0/24", null);
        var byIp = queryService.searchSubnetAggregates(null, null, "198.51.100.7");
        var combined = queryService.searchSubnetAggregates("64500", "203.0.113.0/24", null);

        assertThat(byAsn).extracting(it -> it.asn()).containsOnly("64500");
        assertThat(byHostingName).extracting(it -> it.asnName()).containsOnly("Another ISP");
        assertThat(bySubnet).extracting(it -> it.subnet()).containsOnly("198.51.100.0/24");
        assertThat(byIp).extracting(it -> it.subnet()).containsOnly("198.51.100.0/24");
        assertThat(combined).hasSize(1);
        assertThat(combined.getFirst().subnet()).isEqualTo("203.0.113.0/24");
    }

    @Test
    void shouldFilterObservationsByAsnAndSubnet() {
        var byAsn = queryService.searchObservations("64501", null, null);
        var byHostingName = queryService.searchObservations("Another ISP", null, null);
        var bySubnet = queryService.searchObservations(null, "203.0.113.0/24", null);
        var byIp = queryService.searchObservations(null, null, "203.0.113.19");
        var combined = queryService.searchObservations("64501", "198.51.100.0/24", "198.51.100.7");

        assertThat(byAsn).extracting(it -> it.asn()).containsOnly("64501");
        assertThat(byHostingName).extracting(it -> it.asnName()).containsOnly("Another ISP");
        assertThat(bySubnet).extracting(it -> it.subnet()).contains("203.0.113.0/24");
        assertThat(byIp).extracting(it -> it.ip()).containsOnly("203.0.113.19");
        assertThat(combined).hasSize(1);
        assertThat(combined.getFirst().ip()).isEqualTo("198.51.100.7");
    }

    private void persist(String asn, String asnName, String ipv4, String ipv6) {
        List<ProviderResult> providerResults = List.of(
                new ProviderResult("Google", ProviderGroup.CUSTOM, "US", "DE", LookupStatus.SUCCESS, null, null),
                new ProviderResult("Cloudflare", ProviderGroup.PRIMARY, "CA", "FR", LookupStatus.SUCCESS, null, null)
        );
        TargetIpLookupResponse response = new TargetIpLookupResponse(
                ipv4,
                "IPV4",
                "203.0.113.0/24",
                ipv4,
                ipv6,
                asn,
                asnName,
                new ProviderResultGroupsDto(List.of(), List.of(), List.of()),
                new ResolutionStatsDto(List.of()),
                Map.of()
        );
        persistenceService.persistResolution(
                new TargetIpLookupRequest(ipv4, ProviderGroup.ALL, 6, null, null, true, true, false),
                response,
                new AsnInfo(asn, asnName, "primary"),
                providerResults,
                Instant.parse("2026-03-14T12:00:00Z")
        );
    }

    @TestConfiguration
    static class PersistenceTestConfiguration {
        @Bean
        com.shadowpinger.hostservice.config.IpRegionProperties ipRegionProperties() {
            return new com.shadowpinger.hostservice.config.IpRegionProperties();
        }
    }
}
