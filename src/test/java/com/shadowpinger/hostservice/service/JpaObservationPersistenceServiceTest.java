package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.dto.ProviderResultGroupsDto;
import com.shadowpinger.hostservice.dto.ResolutionStatsDto;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.model.AsnInfo;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.model.ProviderResult;
import com.shadowpinger.hostservice.persistence.repository.AsnSubnetRepository;
import com.shadowpinger.hostservice.persistence.repository.IpObservationRepository;
import com.shadowpinger.hostservice.service.impl.JpaObservationPersistenceService;
import com.shadowpinger.hostservice.util.SubnetCalculator;
import jakarta.persistence.EntityManager;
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
        "spring.datasource.url=jdbc:h2:mem:obs;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false"
})
@Import({SubnetCalculator.class, JpaObservationPersistenceService.class, JpaObservationPersistenceServiceTest.PersistenceTestConfiguration.class})
class JpaObservationPersistenceServiceTest {

    @Autowired
    private JpaObservationPersistenceService persistenceService;

    @Autowired
    private AsnSubnetRepository asnSubnetRepository;

    @Autowired
    private IpObservationRepository ipObservationRepository;

    @Autowired
    private com.shadowpinger.hostservice.config.IpRegionProperties properties;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistObservationsAndAggregateSubnetStats() {
        properties.getStorage().setIpv4PrefixLength(24);
        properties.getStorage().setIpv6PrefixLength(48);

        List<ProviderResult> providerResults = List.of(
                new ProviderResult("Google", ProviderGroup.CUSTOM, "US", "DE", LookupStatus.SUCCESS, null, null),
                new ProviderResult("Netflix", ProviderGroup.CUSTOM, "US", "DE", LookupStatus.SUCCESS, null, null),
                new ProviderResult("Cloudflare", ProviderGroup.PRIMARY, "CA", "FR", LookupStatus.PARTIAL, "timeout", null)
        );

        TargetIpLookupResponse response = new TargetIpLookupResponse(
                "203.0.113.19",
                "IPV4",
                "203.0.113.0/24",
                "203.0.113.19",
                "2001:db8:abcd:12::1",
                "64500",
                "Example ISP",
                new ProviderResultGroupsDto(List.of(), List.of(), List.of()),
                new ResolutionStatsDto(List.of()),
                Map.of()
        );
        TargetIpLookupRequest request = new TargetIpLookupRequest("203.0.113.19", ProviderGroup.ALL, 6, null, "eth0", true, true, false);
        AsnInfo asnInfo = new AsnInfo("64500", "Example ISP", "primary");

        persistenceService.persistResolution(request, response, asnInfo, providerResults, Instant.parse("2026-03-14T12:00:00Z"));
        persistenceService.persistResolution(request, response, asnInfo, providerResults, Instant.parse("2026-03-14T12:05:00Z"));
        entityManager.flush();
        entityManager.clear();

        assertThat(ipObservationRepository.findAll()).hasSize(4);
        assertThat(asnSubnetRepository.findAll()).hasSize(2);
        var ipv4Aggregate = asnSubnetRepository.findAll().stream()
                .filter(it -> it.getFamily().name().equals("IPV4"))
                .findFirst()
                .orElseThrow();
        assertThat(ipv4Aggregate.getObservationCount()).isEqualTo(2);
        assertThat(ipv4Aggregate.getCountryStats())
                .extracting(stat -> stat.getCountryCode() + ":" + stat.getHitCount())
                .contains("US:4", "CA:2");
    }

    @TestConfiguration
    static class PersistenceTestConfiguration {
        @Bean
        com.shadowpinger.hostservice.config.IpRegionProperties ipRegionProperties() {
            return new com.shadowpinger.hostservice.config.IpRegionProperties();
        }
    }
}
