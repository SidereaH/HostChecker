package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.model.ProviderResult;
import com.shadowpinger.hostservice.service.impl.DefaultStatsCalculator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultStatsCalculatorTest {

    private final DefaultStatsCalculator calculator = new DefaultStatsCalculator();

    @Test
    void shouldAggregatePercentagesForIpv4AndIpv6() {
        var stats = calculator.calculate(List.of(
                new ProviderResult("A", ProviderGroup.PRIMARY, "US", "DE", LookupStatus.SUCCESS, null, null),
                new ProviderResult("B", ProviderGroup.CUSTOM, "US", "DE", LookupStatus.SUCCESS, null, null),
                new ProviderResult("C", ProviderGroup.CUSTOM, "FR", "DE", LookupStatus.SUCCESS, null, null),
                new ProviderResult("D", ProviderGroup.CDN, "Yes", "N/A", LookupStatus.SUCCESS, null, null)
        ));

        assertThat(stats.countries()).hasSize(3);
        assertThat(stats.countries().getFirst().countryCode()).isEqualTo("US");
        assertThat(stats.countries().getFirst().ipv4Percent()).isEqualTo(67);
        assertThat(stats.countries().stream().filter(it -> it.countryCode().equals("DE")).findFirst()).get()
                .extracting(it -> it.ipv6Percent()).isEqualTo(100);
    }
}
