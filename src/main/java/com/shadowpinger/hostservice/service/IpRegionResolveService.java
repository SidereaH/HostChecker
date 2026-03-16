package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import reactor.core.publisher.Mono;

public interface IpRegionResolveService {

    Mono<TargetIpLookupResponse> resolve(TargetIpLookupRequest request);
}
