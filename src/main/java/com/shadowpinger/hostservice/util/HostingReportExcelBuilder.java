package com.shadowpinger.hostservice.util;

import com.shadowpinger.hostservice.dto.SubnetAggregateView;
import com.shadowpinger.hostservice.dto.SubnetCountryStatView;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Component
public class HostingReportExcelBuilder {

    public byte[] build(List<SubnetAggregateView> subnets) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Map<String, List<SubnetAggregateView>> byAsn = subnets.stream()
                    .collect(java.util.stream.Collectors.groupingBy(
                            item -> firstNonBlank(item.asn(), "UNKNOWN"),
                            LinkedHashMap::new,
                            java.util.stream.Collectors.toList()
                    ));
            if (byAsn.isEmpty()) {
                var sheet = workbook.createSheet("ASN-UNKNOWN");
                writeHeader(sheet.createRow(0));
                autoSize(sheet);
            } else {
                for (Map.Entry<String, List<SubnetAggregateView>> entry : byAsn.entrySet()) {
                    var sheet = workbook.createSheet(toSheetName(entry.getKey()));
                    writeHeader(sheet.createRow(0));
                    int rowIndex = 1;
                    for (SubnetAggregateView item : entry.getValue()) {
                        writeRow(sheet.createRow(rowIndex++), item);
                    }
                    autoSize(sheet);
                }
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to generate excel report", exception);
        }
    }

    private void writeHeader(Row row) {
        row.createCell(0).setCellValue("Хостинг");
        row.createCell(1).setCellValue("Страна");
        row.createCell(2).setCellValue("Подсеть");
        row.createCell(3).setCellValue("% основного гео");
    }

    private void writeRow(Row row, SubnetAggregateView item) {
        SubnetCountryStatView topCountry = item.countryStats() == null
                ? null
                : item.countryStats().stream().max(Comparator.comparingLong(SubnetCountryStatView::hitCount)).orElse(null);
        long totalHits = item.countryStats() == null
                ? 0
                : item.countryStats().stream().mapToLong(SubnetCountryStatView::hitCount).sum();
        createCell(row, 0, firstNonBlank(item.asnName(), item.asn(), "N/A"));
        createCell(row, 1, topCountry == null ? "N/A" : formatCountry(topCountry));
        createCell(row, 2, firstNonBlank(item.subnet(), "N/A"));
        createCell(row, 3, topCountry == null || totalHits == 0
                ? "0.0%"
                : String.format(Locale.US, "%.1f%%", (topCountry.hitCount() * 100.0) / totalHits));
    }

    private void autoSize(org.apache.poi.ss.usermodel.Sheet sheet) {
        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
        sheet.autoSizeColumn(2);
        sheet.autoSizeColumn(3);
    }

    private String toSheetName(String asn) {
        String safe = asn.replaceAll("[\\\\/?*\\[\\]:]", "_");
        if (safe.isBlank()) {
            safe = "ASN-UNKNOWN";
        }
        if (safe.length() > 31) {
            safe = safe.substring(0, 31);
        }
        return safe;
    }

    private String formatCountry(SubnetCountryStatView country) {
        String code = country.countryCode();
        String name = country.countryName();
        if (name == null || name.isBlank()) {
            return code == null || code.isBlank() ? "N/A" : code;
        }
        if (code == null || code.isBlank()) {
            return name;
        }
        return name + " (" + code + ")";
    }

    private String firstNonBlank(String first, String second, String fallback) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return fallback;
    }

    private String firstNonBlank(String first, String fallback) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return fallback;
    }

    private void createCell(Row row, int index, String value) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
    }
}
