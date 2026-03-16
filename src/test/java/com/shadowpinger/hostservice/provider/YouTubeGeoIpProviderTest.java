package com.shadowpinger.hostservice.provider;

import com.shadowpinger.hostservice.TestDataFactory;
import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.model.ProviderResult;
import com.shadowpinger.hostservice.provider.impl.YouTubeGeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class YouTubeGeoIpProviderTest {

    @Test
    void shouldUseInlineCountryOrGoogleFallbackFromContext() {
        IpRegionProperties properties = new IpRegionProperties();
        properties.setUserAgent("test");
        ProviderHttpClient successClient = request -> new ProviderExecutionOutcome("\"countryCode\":\"FR\"", LookupStatus.SUCCESS, null, "raw");
        YouTubeGeoIpProvider provider = new YouTubeGeoIpProvider(successClient, properties);
        IpRegionProperties.ProviderDefinition definition = TestDataFactory.provider("YouTube");
        definition.setUrl("https://youtube");

        assertThat(provider.lookup(definition, AddressFamily.IPV4, "1.1.1.1", TestDataFactory.context()).value()).isEqualTo("FR");

        ProviderHttpClient fallbackClient = request -> new ProviderExecutionOutcome("no country", LookupStatus.SUCCESS, null, "raw");
        provider = new YouTubeGeoIpProvider(fallbackClient, properties);
        var context = TestDataFactory.context();
        context.providerResults().put("Google", new ProviderResult("Google", ProviderGroup.CUSTOM, "US", "DE", LookupStatus.SUCCESS, null, null));

        assertThat(provider.lookup(definition, AddressFamily.IPV6, "2001:db8::1", context).value()).isEqualTo("DE");
    }
}
