package com.shadowpinger.hostservice.controller;

import com.shadowpinger.hostservice.dto.IpObservationView;
import com.shadowpinger.hostservice.dto.IpAddressAnalyticsView;
import com.shadowpinger.hostservice.dto.IpCountrySummaryRow;
import com.shadowpinger.hostservice.dto.ProviderObservationView;
import com.shadowpinger.hostservice.dto.BulkTargetIpLookupResponse;
import com.shadowpinger.hostservice.dto.AsnScanExecutionView;
import com.shadowpinger.hostservice.dto.AsnScanProbeView;
import com.shadowpinger.hostservice.dto.CountryStatDto;
import com.shadowpinger.hostservice.dto.ProviderResultGroupsDto;
import com.shadowpinger.hostservice.dto.ResolveExecutionView;
import com.shadowpinger.hostservice.dto.ResolutionStatsDto;
import com.shadowpinger.hostservice.dto.SubnetAggregateView;
import com.shadowpinger.hostservice.dto.SubnetCountryStatView;
import com.shadowpinger.hostservice.dto.SubnetDetailView;
import com.shadowpinger.hostservice.service.IpRegionResolveService;
import com.shadowpinger.hostservice.service.AsnScanService;
import com.shadowpinger.hostservice.service.ObservationQueryService;
import com.shadowpinger.hostservice.service.TargetExpansionService;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.util.ChartDataBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@WebFluxTest(AdminController.class)
@Import({com.shadowpinger.hostservice.exception.GlobalExceptionHandler.class, ChartDataBuilder.class})
class AdminControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private IpRegionResolveService resolveService;

    @MockBean
    private AsnScanService asnScanService;

    @MockBean
    private ObservationQueryService observationQueryService;

    @MockBean
    private TargetExpansionService targetExpansionService;

    @BeforeEach
    void setUp() {
        when(observationQueryService.getSubnetAggregates()).thenReturn(List.of(subnet()));
        when(observationQueryService.getRecentObservations()).thenReturn(List.of(observation()));
        when(observationQueryService.getResolveHistory()).thenReturn(List.of(history()));
        when(observationQueryService.searchSubnetAggregates(any(), any(), any())).thenReturn(List.of(subnet()));
        when(observationQueryService.searchObservations(any(), any(), any())).thenReturn(List.of(observation()));
        when(observationQueryService.searchResolveHistory(any(), any())).thenReturn(List.of(history()));
        when(observationQueryService.getSubnetDetail(any(), any())).thenReturn(new SubnetDetailView(
                subnet(),
                List.of(observation()),
                Map.of("Google", 2L),
                Map.of("US", 4L)
        ));
        when(observationQueryService.getIpAnalytics(any())).thenReturn(ipDetail());
        when(asnScanService.getRecentScans()).thenReturn(List.of(scan()));
        when(asnScanService.getScan(any())).thenReturn(scan());
    }

    @Test
    void shouldRenderDashboard() {
        webTestClient.get()
                .uri("/admin/ip-region")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_HTML)
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("Lookup Target IP");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Recent Subnet Checks");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Recent ASN Scans");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Subnet detail");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Resolve History");
                });
    }

    @Test
    void shouldRenderSubnetsPage() {
        webTestClient.get()
                .uri("/admin/ip-region/subnets?asn=64500")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_HTML)
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("Subnet Aggregates");
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.0/24");
                    org.assertj.core.api.Assertions.assertThat(body).contains("/admin/charts.js");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Скачать Excel");
                    org.assertj.core.api.Assertions.assertThat(body).contains("/api/v1/ip-region/report.xlsx");
                });
    }

    @Test
    void shouldRenderObservationsPage() {
        webTestClient.get()
                .uri("/admin/ip-region/observations?asn=64500")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_HTML)
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("Observations");
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.19");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Google US");
                });
    }

    @Test
    void shouldRenderResolveHistoryPage() {
        webTestClient.get()
                .uri("/admin/ip-region/resolve-history")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_HTML)
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("Resolve History");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Apply Filter");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Example ISP");
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.0/24");
                });
    }

    @Test
    void shouldRenderResolveResult() {
        when(resolveService.resolve(any())).thenReturn(Mono.just(new TargetIpLookupResponse(
                "203.0.113.19",
                "IPV4",
                "203.0.113.0/24",
                "203.0.113.19",
                null,
                "64500",
                "Example ISP",
                new ProviderResultGroupsDto(List.of(), List.of(), List.of()),
                new ResolutionStatsDto(List.of(
                        new CountryStatDto("US", "United States", 67, 0, 2, 0),
                        new CountryStatDto("CA", "Canada", 33, 0, 1, 0)
                )),
                Map.of("degraded", false)
        )));

        webTestClient.post()
                .uri("/admin/ip-region/resolve")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .bodyValue("targetIp=203.0.113.19&group=ALL&timeoutSeconds=6&includeStats=true&includeAsn=true")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("Lookup Result");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Country Summary");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Top Country");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Open full provider result");
                    org.assertj.core.api.Assertions.assertThat(body).contains("US United States");
                    org.assertj.core.api.Assertions.assertThat(body).contains("67% (2)");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Provider hits: IPv4 2, IPv6 0");
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.19");
                });
    }

    @Test
    void shouldRenderBulkResolveResult() {
        when(targetExpansionService.expand(List.of("203.0.113.19", "198.51.100.0/30")))
                .thenReturn(List.of("203.0.113.19", "198.51.100.1", "198.51.100.2"));
        when(resolveService.resolve(any())).thenReturn(Mono.just(new TargetIpLookupResponse(
                "203.0.113.19",
                "IPV4",
                "203.0.113.0/24",
                "203.0.113.19",
                null,
                "64500",
                "Example ISP",
                new ProviderResultGroupsDto(List.of(), List.of(), List.of()),
                null,
                Map.of("degraded", false)
        )));

        webTestClient.post()
                .uri("/admin/ip-region/resolve-bulk")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .bodyValue("targets=203.0.113.19%0A198.51.100.0/30&group=ALL&timeoutSeconds=6&includeStats=true&includeAsn=true")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("Bulk Result");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Expanded targets: 3");
                });
    }

    @Test
    void shouldRenderAsnScanResult() {
        when(asnScanService.scan(any())).thenReturn(Mono.just(scan()));

        webTestClient.post()
                .uri("/admin/ip-region/asn-scan")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .bodyValue("asn=AS15169&group=ALL&timeoutSeconds=6&pingTimeoutMillis=1000&maxPrefixes=16&includeStats=true&includeAsn=true")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("ASN Scan Result");
                    org.assertj.core.api.Assertions.assertThat(body).contains("AS15169");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Preferred Region");
                    org.assertj.core.api.Assertions.assertThat(body).contains("US");
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.0/24");
                });
    }

    @Test
    void shouldRenderAsnScanDetail() {
        webTestClient.get()
                .uri("/admin/ip-region/asn-scans/1")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("ASN Scan Detail");
                    org.assertj.core.api.Assertions.assertThat(body).contains("AS15169");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Preferred Region");
                    org.assertj.core.api.Assertions.assertThat(body).contains("US");
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.0/24");
                });
    }

    @Test
    void shouldRenderAsnScanAnalytics() {
        webTestClient.get()
                .uri("/admin/ip-region/asn-scans/1/analytics")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("Subnet Analytics");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Countries Inside Scan");
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.0/24");
                    org.assertj.core.api.Assertions.assertThat(body).contains("US");
                });
    }

    @Test
    void shouldRenderIpDetail() {
        String token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString("203.0.113.19".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        webTestClient.get()
                .uri("/admin/ip-region/ips/" + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.19");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Preferred Region");
                    org.assertj.core.api.Assertions.assertThat(body).contains("IP Information");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Country");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Percent");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Checks");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Google US");
                });
    }

    @Test
    void shouldRenderSubnetDetail() {
        String token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString("203.0.113.0/24".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        webTestClient.get()
                .uri("/admin/ip-region/subnets/64500/" + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    org.assertj.core.api.Assertions.assertThat(body).contains("203.0.113.0/24");
                    org.assertj.core.api.Assertions.assertThat(body).contains("Providers");
                    org.assertj.core.api.Assertions.assertThat(body).contains("/admin/charts.js");
                });
    }

    private SubnetAggregateView subnet() {
        return new SubnetAggregateView(1L, "64500", "Example ISP", "203.0.113.0/24", "IPV4", 2,
                Instant.parse("2026-03-14T12:00:00Z"), Instant.parse("2026-03-14T12:05:00Z"), 100,
                List.of(new SubnetCountryStatView("US", "United States", 4)));
    }

    private IpObservationView observation() {
        return new IpObservationView(1L, "203.0.113.19", "203.0.113.0/24", "IPV4", "64500", "Example ISP", "US",
                100, Instant.parse("2026-03-14T12:00:00Z"), "ALL",
                List.of(new ProviderObservationView("Google", "CUSTOM", "US", "SUCCESS", null, "https://example.com/203.0.113.19")));
    }

    private ResolveExecutionView history() {
        return new ResolveExecutionView(1L, Instant.parse("2026-03-14T12:00:00Z"), "ALL", "203.0.113.19", "US", null, null, "64500", "Example ISP", false, 6, List.of("203.0.113.0/24"));
    }

    private AsnScanExecutionView scan() {
        return new AsnScanExecutionView(
                1L,
                "AS15169",
                "Google LLC",
                "COMPLETED",
                1,
                1,
                1,
                0,
                Instant.parse("2026-03-15T12:00:00Z"),
                Instant.parse("2026-03-15T12:05:00Z"),
                List.of(new AsnScanProbeView(1L, "203.0.113.0/24", "203.0.113.1", "IPV4", true, "SCANNED", null, 1L, "AS15169", "Google LLC", Instant.parse("2026-03-15T12:01:00Z")))
        );
    }

    private IpAddressAnalyticsView ipDetail() {
        return new IpAddressAnalyticsView(
                "203.0.113.19",
                "IPV4",
                "203.0.113.0/24",
                "64500",
                "Example ISP",
                "US",
                100,
                1,
                Instant.parse("2026-03-14T12:00:00Z"),
                Instant.parse("2026-03-14T12:00:00Z"),
                Map.of("US", 2L),
                Map.of("Google", 1L),
                List.of(observation())
        );
    }
}
