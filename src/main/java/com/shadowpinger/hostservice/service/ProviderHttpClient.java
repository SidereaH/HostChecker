package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

import java.time.Duration;
import java.util.Map;

public interface ProviderHttpClient {

    ProviderExecutionOutcome execute(Request request);

    record Request(
            String providerId,
            HttpMethod method,
            String url,
            AddressFamily family,
            Duration timeout,
            int retries,
            String proxy,
            String networkInterface,
            HttpHeaders headers,
            String body,
            Map<String, Object> attributes
    ) {
    }
}
