package com.shadowpinger.hostservice.provider;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.model.ProviderRequestContext;

public interface GeoIpProvider {

    String providerKey();

    ProviderExecutionOutcome lookup(IpRegionProperties.ProviderDefinition definition,
                                    AddressFamily family,
                                    String ip,
                                    ProviderRequestContext context);
}
