package com.shadowpinger.hostservice.service;

import reactor.core.publisher.Mono;

import java.util.List;

public interface AsnPrefixDiscoveryService {

    Mono<List<String>> findPrefixes(String asn, int maxPrefixes);
}
