package com.shadowpinger.hostservice.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.exception.BadRequestException;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.service.AsnPrefixDiscoveryService;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class RipeAsnPrefixDiscoveryService implements AsnPrefixDiscoveryService {

    private final ProviderHttpClient httpClient;
    private final IpRegionProperties properties;
    private final ObjectMapper objectMapper;

    public RipeAsnPrefixDiscoveryService(ProviderHttpClient httpClient,
                                         IpRegionProperties properties,
                                         ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<List<String>> findPrefixes(String asn, int maxPrefixes) {
        return Mono.fromCallable(() -> {
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.USER_AGENT, properties.getUserAgent());
            var response = httpClient.execute(new ProviderHttpClient.Request(
                    "ripe-asn-prefixes",
                    HttpMethod.GET,
                    properties.getAsnScan().getPrefixesUrl().replace("{asn}", asn),
                    AddressFamily.IPV4,
                    Duration.ofSeconds(properties.getClient().getResponseTimeout().toSeconds()),
                    properties.getClient().getRetries(),
                    null,
                    null,
                    headers,
                    null,
                    java.util.Map.of()
            ));
            if (response.status() != LookupStatus.SUCCESS || response.value() == null) {
                throw new BadRequestException("ASN prefix lookup failed for " + asn);
            }
            JsonNode root = objectMapper.readTree(response.value());
            JsonNode prefixesNode = root.path("data").path("prefixes");
            List<String> result = new ArrayList<>();
            for (JsonNode prefixNode : prefixesNode) {
                String prefix = prefixNode.path("prefix").asText(null);
                if (prefix != null && !prefix.isBlank()) {
                    result.add(prefix);
                }
                if (result.size() >= maxPrefixes) {
                    break;
                }
            }
            if (result.isEmpty()) {
                throw new BadRequestException("No prefixes found for " + asn);
            }
            return List.copyOf(result);
        });
    }
}
