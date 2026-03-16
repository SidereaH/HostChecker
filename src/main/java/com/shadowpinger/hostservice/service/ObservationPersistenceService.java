package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.model.AsnInfo;
import com.shadowpinger.hostservice.model.ProviderResult;

import java.time.Instant;
import java.util.List;

public interface ObservationPersistenceService {

    Long persistResolution(TargetIpLookupRequest request,
                           TargetIpLookupResponse response,
                           AsnInfo asnInfo,
                           List<ProviderResult> providerResults,
                           Instant resolvedAt);
}
