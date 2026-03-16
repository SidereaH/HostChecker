package com.shadowpinger.hostservice.dto;

public record SubnetCountryStatView(
        String countryCode,
        String countryName,
        long hitCount
) {
}
