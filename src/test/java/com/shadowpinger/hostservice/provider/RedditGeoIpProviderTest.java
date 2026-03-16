package com.shadowpinger.hostservice.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shadowpinger.hostservice.TestDataFactory;
import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.provider.impl.RedditGeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import com.shadowpinger.hostservice.util.JsonExtractor;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class RedditGeoIpProviderTest {

    @Test
    void shouldResolveCountryAfterTokenRequest() {
        IpRegionProperties properties = new IpRegionProperties();
        AtomicInteger calls = new AtomicInteger();
        ProviderHttpClient client = request -> calls.getAndIncrement() == 0
                ? new ProviderExecutionOutcome("{\"access_token\":\"abc\"}", LookupStatus.SUCCESS, null, "token")
                : new ProviderExecutionOutcome("{\"data\":{\"userLocation\":{\"countryCode\":\"CA\"}}}", LookupStatus.SUCCESS, null, "lookup");

        RedditGeoIpProvider provider = new RedditGeoIpProvider(client, new JsonExtractor(new ObjectMapper()), properties);
        IpRegionProperties.ProviderDefinition definition = TestDataFactory.provider("Reddit");
        definition.setUrl("https://gql-fed.reddit.com");

        assertThat(provider.lookup(definition, AddressFamily.IPV4, "1.1.1.1", TestDataFactory.context()).value()).isEqualTo("CA");
    }

    @Test
    void shouldReturnNaWhenTokenMissing() {
        ProviderHttpClient client = request -> new ProviderExecutionOutcome("{}", LookupStatus.SUCCESS, null, "token");
        RedditGeoIpProvider provider = new RedditGeoIpProvider(client, new JsonExtractor(new ObjectMapper()), new IpRegionProperties());
        IpRegionProperties.ProviderDefinition definition = TestDataFactory.provider("Reddit");
        definition.setUrl("https://gql-fed.reddit.com");

        var result = provider.lookup(definition, AddressFamily.IPV4, "1.1.1.1", TestDataFactory.context());

        assertThat(result.status()).isEqualTo(LookupStatus.NA);
        assertThat(result.error()).isEqualTo("token_unavailable");
    }
}
