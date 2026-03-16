package com.shadowpinger.hostservice.dto;

public record CountryStatDto(
        String countryCode,
        String countryName,
        int ipv4Percent,
        int ipv6Percent,
        long ipv4Count,
        long ipv6Count
) {
}
