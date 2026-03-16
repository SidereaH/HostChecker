package com.shadowpinger.hostservice;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.model.ProviderRequestContext;

import java.time.Duration;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static TargetIpLookupRequest request() {
        return new TargetIpLookupRequest("1.1.1.1", ProviderGroup.ALL, 6, null, null, true, true, false);
    }

    public static ProviderRequestContext context() {
        return new ProviderRequestContext(request(), Duration.ofSeconds(6), "1.1.1.1", "2001:db8::1");
    }

    public static IpRegionProperties.ProviderDefinition provider(String service) {
        IpRegionProperties.ProviderDefinition definition = new IpRegionProperties.ProviderDefinition();
        definition.setService(service);
        return definition;
    }
}
