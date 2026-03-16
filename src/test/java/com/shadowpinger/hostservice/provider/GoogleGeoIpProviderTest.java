package com.shadowpinger.hostservice.provider;

import com.shadowpinger.hostservice.TestDataFactory;
import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.provider.impl.GoogleGeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleGeoIpProviderTest {

    @Test
    void shouldParseGoogleLocaleOrFallbackToPlayCountryName() {
        IpRegionProperties properties = new IpRegionProperties();
        properties.setUserAgent("test");
        AtomicInteger calls = new AtomicInteger();
        ProviderHttpClient client = request -> {
            if (calls.getAndIncrement() == 0) {
                return new ProviderExecutionOutcome("var x=\"en_US\";", LookupStatus.SUCCESS, null, "raw1");
            }
            return new ProviderExecutionOutcome("<div class=\"yVZQTb\">United States</div>", LookupStatus.SUCCESS, null, "raw2");
        };
        GoogleGeoIpProvider provider = new GoogleGeoIpProvider(client, properties);
        IpRegionProperties.ProviderDefinition definition = TestDataFactory.provider("Google");
        definition.setUrl("https://www.google.com");

        assertThat(provider.lookup(definition, AddressFamily.IPV4, "1.1.1.1", TestDataFactory.context()).value()).isEqualTo("US");

        calls.set(0);
        ProviderHttpClient fallbackClient = request -> calls.getAndIncrement() == 0
                ? new ProviderExecutionOutcome("no markers", LookupStatus.SUCCESS, null, "raw1")
                : new ProviderExecutionOutcome("<div class=\"yVZQTb\">Germany</div>", LookupStatus.SUCCESS, null, "raw2");
        provider = new GoogleGeoIpProvider(fallbackClient, properties);

        assertThat(provider.lookup(definition, AddressFamily.IPV4, "1.1.1.1", TestDataFactory.context()).value()).isEqualTo("DE");
    }
}
