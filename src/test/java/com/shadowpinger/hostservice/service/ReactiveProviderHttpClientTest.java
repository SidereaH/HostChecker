package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.service.impl.ReactiveProviderHttpClient;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReactiveProviderHttpClientTest {

    private final MockWebServer server = new MockWebServer();
    private final ReactiveProviderHttpClient client = new ReactiveProviderHttpClient(new SimpleMeterRegistry());

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void shouldReturnBodyForSuccess() throws Exception {
        server.start();
        server.enqueue(new MockResponse().setResponseCode(200).setBody("{\"ok\":true}"));

        var result = client.execute(request(HttpMethod.GET, server.url("/ok").toString(), Duration.ofSeconds(2)));

        assertThat(result.status()).isEqualTo(LookupStatus.SUCCESS);
        assertThat(result.value()).contains("\"ok\":true");
    }

    @Test
    void shouldTreat403AsNa() throws Exception {
        server.start();
        server.enqueue(new MockResponse().setResponseCode(403).setBody("blocked"));

        var result = client.execute(request(HttpMethod.GET, server.url("/blocked").toString(), Duration.ofSeconds(2)));

        assertThat(result.status()).isEqualTo(LookupStatus.NA);
        assertThat(result.error()).isEqualTo("forbidden");
    }

    @Test
    void shouldTreatTimeoutAsNa() throws Exception {
        server.start();
        server.enqueue(new MockResponse().setBody("late").setBodyDelay(2, java.util.concurrent.TimeUnit.SECONDS));

        var result = client.execute(request(HttpMethod.GET, server.url("/slow").toString(), Duration.ofMillis(200)));

        assertThat(result.status()).isEqualTo(LookupStatus.NA);
        assertThat(result.error()).isEqualTo("timeout");
    }

    private ProviderHttpClient.Request request(HttpMethod method, String url, Duration timeout) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.USER_AGENT, "test");
        return new ProviderHttpClient.Request("provider", method, url, AddressFamily.IPV4, timeout, 0, null, null, headers, null, Map.of());
    }
}
