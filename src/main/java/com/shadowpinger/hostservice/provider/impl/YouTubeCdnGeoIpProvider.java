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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component("youtubeCdnProvider")
public class YouTubeCdnGeoIpProvider implements GeoIpProvider {

    private static final Pattern IATA_PATTERN = Pattern.compile("\\S+\\s+\\S+\\s+\\S+-([a-z]{3})", Pattern.CASE_INSENSITIVE);

    private final ProviderHttpClient httpClient;
    private final JsonExtractor jsonExtractor;
    private final IpRegionProperties properties;

    public YouTubeCdnGeoIpProvider(ProviderHttpClient httpClient, JsonExtractor jsonExtractor, IpRegionProperties properties) {
        this.httpClient = httpClient;
        this.jsonExtractor = jsonExtractor;
        this.properties = properties;
    }

    @Override
    public String providerKey() {
        return "youtubeCdnProvider";
    }

    @Override
    public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition,
                                           AddressFamily family,
                                           String ip,
                                           ProviderRequestContext context) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.USER_AGENT, properties.getUserAgent());
        ProviderExecutionOutcome mapping = httpClient.execute(new ProviderHttpClient.Request(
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
                Map.of("stage", "mapping")
        ));
        String iata = extractIata(mapping.value());
        if (iata == null) {
            return ProviderExecutionOutcome.na("iata_unavailable", mapping.rawResponse());
        }

        HttpHeaders iataHeaders = new HttpHeaders();
        iataHeaders.add(HttpHeaders.USER_AGENT, properties.getUserAgent());
        iataHeaders.add("APC-Auth", properties.getIata().getAuthHeader());
        iataHeaders.add(HttpHeaders.REFERER, properties.getIata().getReferer());
        iataHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        ProviderExecutionOutcome airport = httpClient.execute(new ProviderHttpClient.Request(
                definition.getService(),
                HttpMethod.POST,
                properties.getIata().getUrl(),
                AddressFamily.IPV4,
                context.timeout(),
                properties.getClient().getRetries(),
                context.request().proxy(),
                context.request().networkInterface(),
                iataHeaders,
                "iata=" + iata,
                Map.of("stage", "airport")
        ));
        String country = jsonExtractor.extract(airport.value(), ".airport.country.iso");
        return country == null
                ? ProviderExecutionOutcome.na("invalid_payload", airport.rawResponse())
                : ProviderExecutionOutcome.success(country, airport.rawResponse());
    }

    private String extractIata(String payload) {
        if (payload == null) {
            return null;
        }
        Matcher matcher = IATA_PATTERN.matcher(payload);
        return matcher.find() ? matcher.group(1).toUpperCase() : null;
    }
}
