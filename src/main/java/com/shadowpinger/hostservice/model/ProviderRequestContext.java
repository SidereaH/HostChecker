package com.shadowpinger.hostservice.model;

import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ProviderRequestContext {

    private final TargetIpLookupRequest request;
    private final Duration timeout;
    private final String resolvedIpv4;
    private final String resolvedIpv6;
    private final ConcurrentMap<String, ProviderResult> providerResults = new ConcurrentHashMap<>();
    private final List<String> warnings = new ArrayList<>();

    public ProviderRequestContext(TargetIpLookupRequest request, Duration timeout, String resolvedIpv4, String resolvedIpv6) {
        this.request = request;
        this.timeout = timeout;
        this.resolvedIpv4 = resolvedIpv4;
        this.resolvedIpv6 = resolvedIpv6;
    }

    public TargetIpLookupRequest request() {
        return request;
    }

    public Duration timeout() {
        return timeout;
    }

    public String resolvedIpv4() {
        return resolvedIpv4;
    }

    public String resolvedIpv6() {
        return resolvedIpv6;
    }

    public ConcurrentMap<String, ProviderResult> providerResults() {
        return providerResults;
    }

    public List<String> warnings() {
        return warnings;
    }
}
