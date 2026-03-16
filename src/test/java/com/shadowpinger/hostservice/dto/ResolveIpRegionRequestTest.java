package com.shadowpinger.hostservice.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TargetIpLookupRequestTest {

    @Test
    void shouldApplyDefaultsAndNormalizeBlankValues() {
        var request = new TargetIpLookupRequest("1.1.1.1", null, 0, " ", " ", true, true, false);

        assertThat(request.group()).isEqualTo(com.shadowpinger.hostservice.model.ProviderGroup.ALL);
        assertThat(request.timeoutSeconds()).isEqualTo(6);
        assertThat(request.targetIp()).isEqualTo("1.1.1.1");
        assertThat(request.proxy()).isEqualTo(" ");
        assertThat(request.networkInterface()).isEqualTo(" ");
    }

    @Test
    void shouldKeepExplicitValues() {
        var request = new TargetIpLookupRequest("8.8.8.8", com.shadowpinger.hostservice.model.ProviderGroup.CUSTOM, 7, null, null, false, false, false);

        assertThat(request.group()).isEqualTo(com.shadowpinger.hostservice.model.ProviderGroup.CUSTOM);
        assertThat(request.timeoutSeconds()).isEqualTo(7);
        assertThat(request.targetIp()).isEqualTo("8.8.8.8");
    }
}
