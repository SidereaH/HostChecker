package com.shadowpinger.hostservice.controller;

import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.exception.BadRequestException;
import com.shadowpinger.hostservice.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@WebFluxTest
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.ThrowingController.class})
class GlobalExceptionHandlerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private com.shadowpinger.hostservice.service.ObservationQueryService observationQueryService;

    @MockBean
    private com.shadowpinger.hostservice.util.ChartDataBuilder chartDataBuilder;

    @MockBean
    private com.shadowpinger.hostservice.service.IpRegionResolveService resolveService;

    @MockBean
    private com.shadowpinger.hostservice.service.AsnScanService asnScanService;

    @MockBean
    private com.shadowpinger.hostservice.service.TargetExpansionService targetExpansionService;

    @MockBean
    private com.shadowpinger.hostservice.util.SubnetCalculator subnetCalculator;

    @Test
    void shouldRenderBadRequestException() {
        webTestClient.post()
                .uri("/test/bad-request")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"group":"ALL","timeoutSeconds":6,"includeStats":true,"includeAsn":true,"includeRaw":false}
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo("broken");
    }

    @Test
    void shouldRenderValidationErrors() {
        webTestClient.post()
                .uri("/test/validation")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"group":"ALL","timeoutSeconds":6,"includeStats":true,"includeAsn":true,"includeRaw":false,"targetIp":"999.999.999.999"}
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.validationErrors.targetIp").exists();
    }

    @RestController
    static class ThrowingController {
        @PostMapping("/test/bad-request")
        public Mono<Void> badRequest(@RequestBody String ignored) {
            return Mono.error(new BadRequestException("broken"));
        }

        @PostMapping("/test/validation")
        public Mono<Void> validation(@org.springframework.web.bind.annotation.RequestBody @jakarta.validation.Valid TargetIpLookupRequest request) {
            return Mono.empty();
        }
    }
}
