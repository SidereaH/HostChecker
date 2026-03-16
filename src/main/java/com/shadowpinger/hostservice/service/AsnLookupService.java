package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.model.AsnInfo;
import reactor.core.publisher.Mono;

public interface AsnLookupService {

    Mono<AsnInfo> resolve(String ipv4, String ipv6, TargetIpLookupRequest request);
}
