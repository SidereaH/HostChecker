package com.shadowpinger.hostservice.controller;

import com.shadowpinger.hostservice.dto.ProviderResultGroupsDto;
import com.shadowpinger.hostservice.dto.AsnScanExecutionView;
import com.shadowpinger.hostservice.dto.AsnScanProbeView;
import com.shadowpinger.hostservice.dto.IpObservationView;
import com.shadowpinger.hostservice.dto.ProviderObservationView;
import com.shadowpinger.hostservice.dto.SubnetAggregateView;
import com.shadowpinger.hostservice.dto.SubnetCountryStatView;
import com.shadowpinger.hostservice.dto.TargetIpLookupResponse;
import com.shadowpinger.hostservice.service.IpRegionResolveService;
import com.shadowpinger.hostservice.service.AsnScanService;
import com.shadowpinger.hostservice.service.ObservationQueryService;
import com.shadowpinger.hostservice.service.TargetExpansionService;
import com.shadowpinger.hostservice.util.HostingReportExcelBuilder;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;

@WebFluxTest(IpRegionController.class)
class IpRegionControllerTest {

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

    @MockBean
    private HostingReportExcelBuilder hostingReportExcelBuilder;

    @Test
    void shouldServeResolveEndpoint() {
        when(resolveService.resolve(ArgumentMatchers.any()))
                .thenReturn(Mono.just(new TargetIpLookupResponse(
                        "1.1.1.1",
                        "IPV4",
                        "1.1.1.0/24",
                        "1.1.1.1",
                        null,
                        "12345",
                        "Example ISP",
                        new ProviderResultGroupsDto(List.of(), List.of(), List.of()),
                        null,
                        Map.of("degraded", false)
                )));

        webTestClient.post()
                .uri("/api/v1/ip-region/resolve")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"targetIp":"1.1.1.1","group":"ALL","timeoutSeconds":6,"includeStats":true,"includeAsn":true,"includeRaw":false}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.targetIp").isEqualTo("1.1.1.1")
                .jsonPath("$.subnet").isEqualTo("1.1.1.0/24")
                .jsonPath("$.asn").isEqualTo("12345");
    }

    @Test
    void shouldServeBulkResolveEndpoint() {
        when(targetExpansionService.expand(List.of("203.0.113.0/30")))
                .thenReturn(List.of("203.0.113.1", "203.0.113.2"));
        when(resolveService.resolve(ArgumentMatchers.any()))
                .thenReturn(Mono.just(new TargetIpLookupResponse(
                        "203.0.113.1",
                        "IPV4",
                        "203.0.113.0/24",
                        "203.0.113.1",
                        null,
                        "64500",
                        "Example ISP",
                        new ProviderResultGroupsDto(List.of(), List.of(), List.of()),
                        null,
                        Map.of("degraded", false)
                )));

        webTestClient.post()
                .uri("/api/v1/ip-region/resolve-bulk")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"targets":["203.0.113.0/30"],"group":"ALL","timeoutSeconds":6,"includeStats":true,"includeAsn":true,"includeRaw":false}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.requestedTargets").isEqualTo(1)
                .jsonPath("$.expandedTargets").isEqualTo(2)
                .jsonPath("$.results[0].subnet").isEqualTo("203.0.113.0/24");
    }

    @Test
    void shouldServeAsnScanEndpoint() {
        when(asnScanService.scan(ArgumentMatchers.any()))
                .thenReturn(Mono.just(new AsnScanExecutionView(
                        1L,
                        "AS15169",
                        "Google LLC",
                        "COMPLETED",
                        1,
                        1,
                        1,
                        0,
                        java.time.Instant.parse("2026-03-15T12:00:00Z"),
                        java.time.Instant.parse("2026-03-15T12:05:00Z"),
                        List.of(new AsnScanProbeView(1L, "203.0.113.0/24", "203.0.113.1", "IPV4", true, "SCANNED", null, 1L, "AS15169", "Google LLC", java.time.Instant.parse("2026-03-15T12:01:00Z")))
                )));

        webTestClient.post()
                .uri("/api/v1/ip-region/asn-scan")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"asn":"AS15169","group":"ALL","timeoutSeconds":6,"pingTimeoutMillis":1000,"maxPrefixes":16,"includeStats":true,"includeAsn":true,"includeRaw":false}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.asn").isEqualTo("AS15169")
                .jsonPath("$.probes[0].subnet").isEqualTo("203.0.113.0/24");
    }

    @Test
    void shouldFilterSubnetAggregatesByQueryParams() {
        when(observationQueryService.searchSubnetAggregates("64500", "203.0.113.0/24", "203.0.113.19"))
                .thenReturn(List.of(new SubnetAggregateView(
                        1L,
                        "64500",
                        "Example ISP",
                        "203.0.113.0/24",
                        "IPV4",
                        2,
                        java.time.Instant.parse("2026-03-14T12:00:00Z"),
                        java.time.Instant.parse("2026-03-14T12:05:00Z"),
                        100,
                        List.of(new SubnetCountryStatView("US", "United States", 4))
                )));

        webTestClient.get()
                .uri("/api/v1/ip-region/subnets?asn=64500&subnet=203.0.113.0/24&ip=203.0.113.19")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].asn").isEqualTo("64500")
                .jsonPath("$[0].subnet").isEqualTo("203.0.113.0/24");
    }

    @Test
    void shouldFilterObservationsByQueryParams() {
        when(observationQueryService.searchObservations("64500", "203.0.113.0/24", "203.0.113.19"))
                .thenReturn(List.of(new IpObservationView(
                        1L,
                        "203.0.113.19",
                        "203.0.113.0/24",
                        "IPV4",
                        "64500",
                        "Example ISP",
                        "US",
                        100,
                        java.time.Instant.parse("2026-03-14T12:00:00Z"),
                        "ALL",
                        List.of(new ProviderObservationView("Google", "CUSTOM", "US", "SUCCESS", null, "https://example.com/203.0.113.19"))
                )));

        webTestClient.get()
                .uri("/api/v1/ip-region/observations?asn=64500&subnet=203.0.113.0/24&ip=203.0.113.19")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].ip").isEqualTo("203.0.113.19")
                .jsonPath("$[0].providers[0].service").isEqualTo("Google");
    }

    @Test
    void shouldDownloadHostingReportAsExcel() {
        byte[] workbookBytes = createWorkbookBytes();
        when(observationQueryService.searchSubnetAggregates("64500", "203.0.113.0/24", "203.0.113.19"))
                .thenReturn(List.of(
                        new SubnetAggregateView(
                                1L,
                                "64500",
                                "Example ISP",
                                "203.0.113.0/24",
                                "IPV4",
                                2,
                                java.time.Instant.parse("2026-03-14T12:00:00Z"),
                                java.time.Instant.parse("2026-03-14T12:05:00Z"),
                                100,
                                List.of(new SubnetCountryStatView("US", "United States", 4))
                        ),
                        new SubnetAggregateView(
                                2L,
                                "64501",
                                "Other ISP",
                                "198.51.100.0/24",
                                "IPV4",
                                2,
                                java.time.Instant.parse("2026-03-14T12:00:00Z"),
                                java.time.Instant.parse("2026-03-14T12:05:00Z"),
                                100,
                                List.of(new SubnetCountryStatView("DE", "Germany", 4))
                        )
                ));
        when(hostingReportExcelBuilder.build(ArgumentMatchers.argThat(list ->
                list.size() == 1 && "203.0.113.0/24".equals(list.getFirst().subnet())
        ))).thenReturn(workbookBytes);

        byte[] response = webTestClient.get()
                .uri("/api/v1/ip-region/report.xlsx?asn=64500&subnet=203.0.113.0/24&ip=203.0.113.19&country=US")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .expectHeader().valueMatches("Content-Disposition", "attachment; filename=\"hosting-report-.*\\.xlsx\"")
                .expectBody(byte[].class)
                .returnResult()
                .getResponseBody();

        org.assertj.core.api.Assertions.assertThat(response).isNotNull();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(response))) {
            var sheet = workbook.getSheetAt(0);
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Хостинг");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(2).getStringCellValue()).isEqualTo("203.0.113.0/24");
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    private byte[] createWorkbookBytes() {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Hosting Report");
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("Хостинг");
            header.createCell(1).setCellValue("Страна");
            header.createCell(2).setCellValue("Подсеть");
            header.createCell(3).setCellValue("% основного гео");
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("Example ISP");
            row.createCell(1).setCellValue("United States (US)");
            row.createCell(2).setCellValue("203.0.113.0/24");
            row.createCell(3).setCellValue("100.0%");
            workbook.write(output);
            return output.toByteArray();
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }
}
