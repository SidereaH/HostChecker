package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.AsnInfo;
import com.shadowpinger.hostservice.service.AsnLookupService;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import com.shadowpinger.hostservice.util.JsonExtractor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

@Service
public class DefaultAsnLookupService implements AsnLookupService {

    private final IpRegionProperties properties;
    private final ProviderHttpClient httpClient;
    private final JsonExtractor jsonExtractor;

    public DefaultAsnLookupService(IpRegionProperties properties, ProviderHttpClient httpClient, JsonExtractor jsonExtractor) {
        this.properties = properties;
        this.httpClient = httpClient;
        this.jsonExtractor = jsonExtractor;
    }

    @Override
    public Mono<AsnInfo> resolve(String ipv4, String ipv6, TargetIpLookupRequest request) {
        String ip = ipv4 != null ? ipv4 : ipv6;
        if (ip == null) {
            return Mono.just(new AsnInfo(null, null, null));
        }
        AddressFamily family = ipv4 != null ? AddressFamily.IPV4 : AddressFamily.IPV6;
        AsnInfo primary = lookup(ip, family, request, properties.getAsn().getPrimary(), "primary");
        if (primary.asn() != null && primary.asnName() != null) {
            return Mono.just(primary);
        }
        return Mono.just(lookup(ip, family, request, properties.getAsn().getBackup(), "backup"));
    }

    private AsnInfo lookup(String ip,
                           AddressFamily family,
                           TargetIpLookupRequest request,
                           IpRegionProperties.Endpoint endpoint,
                           String source) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.USER_AGENT, properties.getUserAgent());
        var response = httpClient.execute(new ProviderHttpClient.Request(
                "asn-" + source,
                HttpMethod.GET,
                endpoint.getUrl().replace("{ip}", ip),
                family,
                Duration.ofSeconds(request.timeoutSeconds()),
                properties.getClient().getRetries(),
                request.proxy(),
                request.networkInterface(),
                headers,
                null,
                Map.of("stage", source)
        ));
        String asn = jsonExtractor.extract(response.value(), endpoint.getAsnPath());
        String asnName = jsonExtractor.extract(response.value(), endpoint.getAsnNamePath());
        return new AsnInfo(asn, asnName, source);
    }
}
