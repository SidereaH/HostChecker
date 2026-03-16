package com.shadowpinger.hostservice.provider.impl;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderRequestContext;
import com.shadowpinger.hostservice.provider.GeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component("googleProvider")
public class GoogleGeoIpProvider implements GeoIpProvider {

    private static final Pattern PRIMARY = Pattern.compile("\"[a-z]{2}_([A-Z]{2})\"");
    private static final Pattern SECONDARY = Pattern.compile("\"[a-z]{2}-([A-Z]{2})\"");
    private static final Pattern COUNTRY_NAME = Pattern.compile("<div class=\"yVZQTb\">([^<(]+)");

    private final ProviderHttpClient httpClient;
    private final IpRegionProperties properties;

    public GoogleGeoIpProvider(ProviderHttpClient httpClient, IpRegionProperties properties) {
        this.httpClient = httpClient;
        this.properties = properties;
    }

    @Override
    public String providerKey() {
        return "googleProvider";
    }

    @Override
    public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition,
                                           AddressFamily family,
                                           String ip,
                                           ProviderRequestContext context) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.USER_AGENT, properties.getUserAgent());
        ProviderExecutionOutcome first = httpClient.execute(new ProviderHttpClient.Request(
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
        if (first.value() != null) {
            String code = find(first.value(), PRIMARY, SECONDARY);
            if (code != null) {
                return ProviderExecutionOutcome.success(code, first.value());
            }
        }

        ProviderExecutionOutcome fallback = httpClient.execute(new ProviderHttpClient.Request(
                definition.getService(),
                HttpMethod.GET,
                "https://play.google.com/",
                family,
                context.timeout(),
                properties.getClient().getRetries(),
                context.request().proxy(),
                context.request().networkInterface(),
                headers,
                null,
                Map.of("fallback", true)
        ));
        String countryName = fallback.value() == null ? null : find(fallback.value(), COUNTRY_NAME);
        String code = countryName == null ? null : mapCountryName(countryName.trim());
        return code == null
                ? ProviderExecutionOutcome.na("invalid_payload", fallback.rawResponse())
                : ProviderExecutionOutcome.success(code, fallback.value());
    }

    private String find(String payload, Pattern... patterns) {
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(payload);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        }
        return null;
    }

    private String mapCountryName(String countryName) {
        return switch (countryName.toLowerCase()) {
            case "united states" -> "US";
            case "united kingdom" -> "GB";
            case "russia" -> "RU";
            case "germany" -> "DE";
            case "france" -> "FR";
            default -> countryName.length() == 2 ? countryName.toUpperCase() : null;
        };
    }
}
