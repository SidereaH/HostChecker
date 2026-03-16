package com.shadowpinger.hostservice.dto;

public record IpCountrySummaryRow(
        String country,
        String code,
        long number,
        String percent
) {
}
