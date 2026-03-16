package com.shadowpinger.hostservice.model;

public record ProviderExecutionOutcome(
        String value,
        LookupStatus status,
        String error,
        String rawResponse
) {

    public static ProviderExecutionOutcome success(String value, String rawResponse) {
        return new ProviderExecutionOutcome(value, LookupStatus.SUCCESS, null, rawResponse);
    }

    public static ProviderExecutionOutcome na(String error, String rawResponse) {
        return new ProviderExecutionOutcome(null, LookupStatus.NA, error, rawResponse);
    }

    public static ProviderExecutionOutcome error(String error, String rawResponse) {
        return new ProviderExecutionOutcome(null, LookupStatus.ERROR, error, rawResponse);
    }
}
