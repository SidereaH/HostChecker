package com.shadowpinger.hostservice.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shadowpinger.hostservice.TestDataFactory;
import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.provider.impl.YouTubeCdnGeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import com.shadowpinger.hostservice.util.JsonExtractor;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class YouTubeCdnGeoIpProviderTest {

    @Test
    void shouldResolveCountryByIataLookup() {
        IpRegionProperties properties = new IpRegionProperties();
        properties.setUserAgent("test");
        properties.getIata().setUrl("https://airport");
        properties.getIata().setAuthHeader("auth");
        properties.getIata().setReferer("ref");
        AtomicInteger calls = new AtomicInteger();
        ProviderHttpClient client = request -> calls.getAndIncrement() == 0
                ? new ProviderExecutionOutcome("foo bar baz-fra", LookupStatus.SUCCESS, null, "map")
                : new ProviderExecutionOutcome("{\"airport\":{\"country\":{\"iso\":\"DE\"}}}", LookupStatus.SUCCESS, null, "airport");
        YouTubeCdnGeoIpProvider provider = new YouTubeCdnGeoIpProvider(client, new JsonExtractor(new ObjectMapper()), properties);
        IpRegionProperties.ProviderDefinition definition = TestDataFactory.provider("YouTube CDN");
        definition.setUrl("https://mapping");

        assertThat(provider.lookup(definition, AddressFamily.IPV6, "2001:db8::1", TestDataFactory.context()).value()).isEqualTo("DE");
    }

    @Test
    void shouldReturnNaWhenIataUnavailable() {
        ProviderHttpClient client = request -> new ProviderExecutionOutcome("no iata", LookupStatus.SUCCESS, null, "map");
        YouTubeCdnGeoIpProvider provider = new YouTubeCdnGeoIpProvider(client, new JsonExtractor(new ObjectMapper()), new IpRegionProperties());
        IpRegionProperties.ProviderDefinition definition = TestDataFactory.provider("YouTube CDN");
        definition.setUrl("https://mapping");

        var result = provider.lookup(definition, AddressFamily.IPV6, "2001:db8::1", TestDataFactory.context());

        assertThat(result.status()).isEqualTo(LookupStatus.NA);
        assertThat(result.error()).isEqualTo("iata_unavailable");
    }
}
