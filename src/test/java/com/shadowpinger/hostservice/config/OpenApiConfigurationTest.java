package com.shadowpinger.hostservice.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigurationTest {

    @Test
    void shouldCreateOpenApiBean() {
        var api = new OpenApiConfiguration().ipRegionOpenApi();

        assertThat(api.getInfo().getTitle()).isEqualTo("IP Region API");
        assertThat(api.getInfo().getVersion()).isEqualTo("v1");
    }
}
