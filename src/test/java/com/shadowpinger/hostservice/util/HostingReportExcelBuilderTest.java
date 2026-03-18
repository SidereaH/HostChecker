package com.shadowpinger.hostservice.util;

import com.shadowpinger.hostservice.dto.SubnetAggregateView;
import com.shadowpinger.hostservice.dto.SubnetCountryStatView;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;

class HostingReportExcelBuilderTest {

    private final HostingReportExcelBuilder builder = new HostingReportExcelBuilder();

    @Test
    void shouldBuildHostingExcelReport() throws Exception {
        byte[] bytes = builder.build(List.of(
                new SubnetAggregateView(
                        1L,
                        "64500",
                        "Example ISP",
                        "203.0.113.0/24",
                        "IPV4",
                        2,
                        Instant.parse("2026-03-14T12:00:00Z"),
                        Instant.parse("2026-03-14T12:05:00Z"),
                        100,
                        List.of(
                                new SubnetCountryStatView("US", "United States", 4),
                                new SubnetCountryStatView("CA", "Canada", 2)
                        )
                )
        ));

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = workbook.getSheetAt(0);
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Хостинг");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(1).getStringCellValue()).isEqualTo("Страна");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(2).getStringCellValue()).isEqualTo("Подсеть");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(3).getStringCellValue()).isEqualTo("% основного гео");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("Example ISP");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("United States (US)");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(2).getStringCellValue()).isEqualTo("203.0.113.0/24");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(3).getStringCellValue()).isEqualTo("66.7%");
        }
    }

    @Test
    void shouldCreateSeparateSheetPerAsn() throws Exception {
        byte[] bytes = builder.build(List.of(
                new SubnetAggregateView(
                        1L,
                        "AS64500",
                        "Example ISP",
                        "203.0.113.0/24",
                        "IPV4",
                        1,
                        Instant.parse("2026-03-14T12:00:00Z"),
                        Instant.parse("2026-03-14T12:05:00Z"),
                        100,
                        List.of(new SubnetCountryStatView("US", "United States", 1))
                ),
                new SubnetAggregateView(
                        2L,
                        "AS64501",
                        "Second ISP",
                        "198.51.100.0/24",
                        "IPV4",
                        1,
                        Instant.parse("2026-03-14T12:00:00Z"),
                        Instant.parse("2026-03-14T12:05:00Z"),
                        100,
                        List.of(new SubnetCountryStatView("DE", "Germany", 1))
                )
        ));

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            org.assertj.core.api.Assertions.assertThat(workbook.getNumberOfSheets()).isEqualTo(2);
            org.assertj.core.api.Assertions.assertThat(workbook.getSheet("AS64500")).isNotNull();
            org.assertj.core.api.Assertions.assertThat(workbook.getSheet("AS64501")).isNotNull();
        }
    }
}
