package com.shadowpinger.hostservice.provider.impl;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderRequestContext;
import com.shadowpinger.hostservice.model.ProviderResult;
import com.shadowpinger.hostservice.provider.GeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component("youtubeProvider")
public class YouTubeGeoIpProvider implements GeoIpProvider {

    private static final Pattern COUNTRY_CODE = Pattern.compile("\"countryCode\":\"([A-Z]{2})\"");

    private final ProviderHttpClient httpClient;
    private final IpRegionProperties properties;

    public YouTubeGeoIpProvider(ProviderHttpClient httpClient, IpRegionProperties properties) {
        this.httpClient = httpClient;
        this.properties = properties;
    }

    @Override
    public String providerKey() {
        return "youtubeProvider";
    }

    @Override
    public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition,
                                           AddressFamily family,
                                           String ip,
                                           ProviderRequestContext context) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.USER_AGENT, properties.getUserAgent());
        ProviderExecutionOutcome response = httpClient.execute(new ProviderHttpClient.Request(
                definition.getService(),
                HttpMethod.GET,
                definition.getUrl(),
                family,
                context.timeout(),
                properties.getClient().getRetries(),
                context.request().proxy(),
                context.request().networkInterface(),
                headers,
                null,
                Map.of()
        ));
        if (response.value() != null) {
            Matcher matcher = COUNTRY_CODE.matcher(response.value());
            if (matcher.find()) {
                return ProviderExecutionOutcome.success(matcher.group(1), response.value());
            }
        }
        ProviderResult google = context.providerResults().get("Google");
        String fallback = google == null
                ? null
                : (family == AddressFamily.IPV4 ? google.ipv4() : google.ipv6());
        return fallback == null
                ? ProviderExecutionOutcome.na("invalid_payload", response.rawResponse())
                : ProviderExecutionOutcome.success(fallback, response.rawResponse());
    }
}
