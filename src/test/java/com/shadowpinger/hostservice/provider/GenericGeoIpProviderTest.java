package com.shadowpinger.hostservice.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shadowpinger.hostservice.TestDataFactory;
import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.provider.impl.GenericGeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import com.shadowpinger.hostservice.util.JsonExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;

class GenericGeoIpProviderTest {

    private final IpRegionProperties properties = properties();
    private final JsonExtractor extractor = new JsonExtractor(new ObjectMapper());

    @Test
    void shouldParseJsonPathPayload() {
        ProviderHttpClient client = request -> new ProviderExecutionOutcome("{\"country\":{\"iso_code\":\"US\"}}", LookupStatus.SUCCESS, null, "{}");
        GenericGeoIpProvider provider = new GenericGeoIpProvider(client, extractor, properties);
        IpRegionProperties.ProviderDefinition definition = TestDataFactory.provider("json");
        definition.setMethod(HttpMethod.GET);
        definition.setUrl("https://example.com/{ip}");
        definition.setParserType(IpRegionProperties.ParserType.JSON_PATH);
        definition.setParserExpression(".country.iso_code");

        var result = provider.lookup(definition, AddressFamily.IPV4, "1.1.1.1", TestDataFactory.context());

        assertThat(result.value()).isEqualTo("US");
        assertThat(result.status()).isEqualTo(LookupStatus.SUCCESS);
    }

    @Test
    void shouldParseRegexAndKeyValuePayloadsAndRespectTransportOverride() {
        ProviderHttpClient client = request -> {
            assertThat(request.family()).isEqualTo(AddressFamily.IPV4);
            if (request.url().contains("regex")) {
                return new ProviderExecutionOutcome("Region: \"DE\"", LookupStatus.SUCCESS, null, "Region: \"DE\"");
            }
            return new ProviderExecutionOutcome("loc=FR\nip=1.1.1.1", LookupStatus.SUCCESS, null, "loc=FR");
        };
        GenericGeoIpProvider provider = new GenericGeoIpProvider(client, extractor, properties);

        IpRegionProperties.ProviderDefinition regex = TestDataFactory.provider("regex");
        regex.setUrl("https://regex");
        regex.setParserType(IpRegionProperties.ParserType.REGEX);
        regex.setParserExpression("Region:\\s*\"([A-Z]{2})");
        regex.setTransportIpVersion("IPV4");

        IpRegionProperties.ProviderDefinition keyValue = TestDataFactory.provider("keyValue");
        keyValue.setUrl("https://kv");
        keyValue.setParserType(IpRegionProperties.ParserType.KEY_VALUE);
        keyValue.setParserExpression("loc");

        assertThat(provider.lookup(regex, AddressFamily.IPV6, "2001:db8::1", TestDataFactory.context()).value()).isEqualTo("DE");
        assertThat(provider.lookup(keyValue, AddressFamily.IPV4, "1.1.1.1", TestDataFactory.context()).value()).isEqualTo("FR");
    }

    @Test
    void shouldReturnNaForInvalidPayload() {
        ProviderHttpClient client = request -> new ProviderExecutionOutcome("<html>blocked</html>", LookupStatus.SUCCESS, null, "<html>blocked</html>");
        GenericGeoIpProvider provider = new GenericGeoIpProvider(client, extractor, properties);
        IpRegionProperties.ProviderDefinition definition = TestDataFactory.provider("raw");
        definition.setUrl("https://example.com");
        definition.setParserType(IpRegionProperties.ParserType.RAW);

        var result = provider.lookup(definition, AddressFamily.IPV4, "1.1.1.1", TestDataFactory.context());

        assertThat(result.status()).isEqualTo(LookupStatus.NA);
        assertThat(result.error()).isEqualTo("invalid_payload");
    }

    private static IpRegionProperties properties() {
        IpRegionProperties properties = new IpRegionProperties();
        properties.setUserAgent("test-agent");
        properties.getClient().setRetries(0);
        return properties;
    }
}
