package com.shadowpinger.hostservice.dto;

import java.util.List;
import java.util.Map;

public record SubnetDetailView(
        SubnetAggregateView subnet,
        List<IpObservationView> observations,
        Map<String, Long> serviceDistribution,
        Map<String, Long> countryDistribution
) {
}
