package com.shadowpinger.hostservice.dto;

import java.util.List;

public record ProviderResultGroupsDto(
        List<ProviderResultDto> primary,
        List<ProviderResultDto> custom,
        List<ProviderResultDto> cdn
) {
}
