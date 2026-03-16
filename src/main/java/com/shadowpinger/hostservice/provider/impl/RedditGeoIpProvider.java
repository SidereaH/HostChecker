package com.shadowpinger.hostservice.provider.impl;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderRequestContext;
import com.shadowpinger.hostservice.provider.GeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import com.shadowpinger.hostservice.util.JsonExtractor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component("redditProvider")
public class RedditGeoIpProvider implements GeoIpProvider {

    private final ProviderHttpClient httpClient;
    private final JsonExtractor jsonExtractor;
    private final IpRegionProperties properties;

    public RedditGeoIpProvider(ProviderHttpClient httpClient, JsonExtractor jsonExtractor, IpRegionProperties properties) {
        this.httpClient = httpClient;
        this.jsonExtractor = jsonExtractor;
        this.properties = properties;
    }

    @Override
    public String providerKey() {
        return "redditProvider";
    }

    @Override
    public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition,
                                           AddressFamily family,
                                           String ip,
                                           ProviderRequestContext context) {
        HttpHeaders tokenHeaders = new HttpHeaders();
        tokenHeaders.add(HttpHeaders.USER_AGENT, "Reddit/Version 2025.29.0/Build 2529021/Android 13");
        tokenHeaders.add(HttpHeaders.AUTHORIZATION, "Basic b2hYcG9xclpZdWIxa2c6");
        tokenHeaders.setContentType(MediaType.APPLICATION_JSON);
        ProviderExecutionOutcome tokenResponse = httpClient.execute(new ProviderHttpClient.Request(
                definition.getService(),
                HttpMethod.POST,
                "https://www.reddit.com/auth/v2/oauth/access-token/loid",
                family,
                context.timeout(),
                properties.getClient().getRetries(),
                context.request().proxy(),
                context.request().networkInterface(),
                tokenHeaders,
                "{\"scopes\":[\"email\"]}",
                Map.of("stage", "token")
        ));
        String accessToken = jsonExtractor.extract(tokenResponse.value(), ".access_token");
        if (accessToken == null) {
            return ProviderExecutionOutcome.na("token_unavailable", tokenResponse.rawResponse());
        }

        HttpHeaders gqlHeaders = new HttpHeaders();
        gqlHeaders.add(HttpHeaders.USER_AGENT, "Reddit/Version 2025.29.0/Build 2529021/Android 13");
        gqlHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
        gqlHeaders.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {"operationName":"UserLocation","variables":{},"extensions":{"persistedQuery":{"version":1,"sha256Hash":"f07de258c54537e24d7856080f662c1b1268210251e5789c8c08f20d76cc8ab2"}}}
                """;
        ProviderExecutionOutcome result = httpClient.execute(new ProviderHttpClient.Request(
                definition.getService(),
                HttpMethod.POST,
                definition.getUrl(),
                family,
                context.timeout(),
                properties.getClient().getRetries(),
                context.request().proxy(),
                context.request().networkInterface(),
                gqlHeaders,
                body,
                Map.of("stage", "lookup")
        ));
        String country = jsonExtractor.extract(result.value(), ".data.userLocation.countryCode");
        return country == null
                ? ProviderExecutionOutcome.na("invalid_payload", result.rawResponse())
                : ProviderExecutionOutcome.success(country, result.rawResponse());
    }
}
