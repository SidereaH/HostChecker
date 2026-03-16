package com.shadowpinger.hostservice.provider.impl;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderRequestContext;
import com.shadowpinger.hostservice.provider.GeoIpProvider;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import com.shadowpinger.hostservice.util.JsonExtractor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GenericGeoIpProvider implements GeoIpProvider {

    private final ProviderHttpClient httpClient;
    private final JsonExtractor jsonExtractor;
    private final IpRegionProperties properties;

    public GenericGeoIpProvider(ProviderHttpClient httpClient, JsonExtractor jsonExtractor, IpRegionProperties properties) {
        this.httpClient = httpClient;
        this.jsonExtractor = jsonExtractor;
        this.properties = properties;
    }

    @Override
    public String providerKey() {
        return "generic";
    }

    @Override
    public ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition,
                                           AddressFamily family,
                                           String ip,
                                           ProviderRequestContext context) {
        String transport = definition.getTransportIpVersion();
        AddressFamily requestFamily = transport == null ? family :
                ("IPV4".equalsIgnoreCase(transport) ? AddressFamily.IPV4 : AddressFamily.IPV6);

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.USER_AGENT, properties.getUserAgent());
        definition.getHeaders().forEach(headers::add);
        if (definition.getBody() != null) {
            headers.setContentType(definition.getBody().trim().startsWith("{")
                    ? MediaType.APPLICATION_JSON
                    : MediaType.APPLICATION_FORM_URLENCODED);
        }

        String url = applyPlaceholders(definition.getUrl(), ip, context);
        String body = applyPlaceholders(definition.getBody(), ip, context);
        ProviderExecutionOutcome response = httpClient.execute(new ProviderHttpClient.Request(
                definition.getService(),
                definition.getMethod(),
                url,
                requestFamily,
                context.timeout(),
                properties.getClient().getRetries(),
                context.request().proxy(),
                context.request().networkInterface(),
                headers,
                body,
                Map.of("family", family.name())
        ));
        if (response.status() != com.shadowpinger.hostservice.model.LookupStatus.SUCCESS || response.value() == null) {
            return response;
        }
        String parsed = parse(definition, response.value());
        return parsed == null || parsed.isBlank()
                ? ProviderExecutionOutcome.na("invalid_payload", response.value())
                : ProviderExecutionOutcome.success(parsed, response.value());
    }

    private String parse(IpRegionProperties.ProviderDefinition definition, String raw) {
        return switch (definition.getParserType()) {
            case RAW -> sanitize(raw);
            case KEY_VALUE -> extractKeyValue(raw, definition.getParserExpression());
            case REGEX -> extractRegex(raw, definition.getParserExpression(), definition.getParserExpressionSecondary());
            case JSON_PATH -> sanitize(jsonExtractor.extract(raw, definition.getParserExpression()));
        };
    }

    private String sanitize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.isBlank() || "null".equalsIgnoreCase(normalized) || normalized.contains("<html")) {
            return null;
        }
        return normalized;
    }

    private String extractKeyValue(String raw, String key) {
        for (String line : raw.split("\\R")) {
            String[] parts = line.split("=", 2);
            if (parts.length == 2 && parts[0].trim().equals(key)) {
                return sanitize(parts[1]);
            }
        }
        return null;
    }

    private String extractRegex(String raw, String primary, String secondary) {
        String result = match(raw, primary);
        return result != null ? result : match(raw, secondary);
    }

    private String match(String raw, String regex) {
        if (regex == null || regex.isBlank()) {
            return null;
        }
        Matcher matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(raw);
        return matcher.find() ? sanitize(matcher.group(1)) : null;
    }

    private String applyPlaceholders(String template, String ip, ProviderRequestContext context) {
        if (template == null) {
            return null;
        }
        return template
                .replace("{ip}", ip == null ? "" : ip)
                .replace("{spotifyApiKey}", System.getenv().getOrDefault("SPOTIFY_API_KEY", ""))
                .replace("{spotifyClientId}", System.getenv().getOrDefault("SPOTIFY_CLIENT_ID", ""))
                .replace("{iataAuth}", properties.getIata().getAuthHeader() == null ? "" : properties.getIata().getAuthHeader());
    }
}
