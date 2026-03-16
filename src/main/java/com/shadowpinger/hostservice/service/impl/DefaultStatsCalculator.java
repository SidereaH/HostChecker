package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.dto.CountryStatDto;
import com.shadowpinger.hostservice.dto.ResolutionStatsDto;
import com.shadowpinger.hostservice.model.ProviderResult;
import com.shadowpinger.hostservice.service.StatsCalculator;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class DefaultStatsCalculator implements StatsCalculator {

    private static final Pattern COUNTRY_CODE = Pattern.compile("^[A-Z]{2}$");

    @Override
    public ResolutionStatsDto calculate(List<ProviderResult> results) {
        Map<String, Long> ipv4 = results.stream()
                .map(ProviderResult::ipv4)
                .filter(this::isCountryCode)
                .collect(LinkedHashMap::new, (map, code) -> map.merge(code, 1L, Long::sum), Map::putAll);
        Map<String, Long> ipv6 = results.stream()
                .map(ProviderResult::ipv6)
                .filter(this::isCountryCode)
                .collect(LinkedHashMap::new, (map, code) -> map.merge(code, 1L, Long::sum), Map::putAll);

        long ipv4Total = ipv4.values().stream().mapToLong(Long::longValue).sum();
        long ipv6Total = ipv6.values().stream().mapToLong(Long::longValue).sum();
        Set<String> codes = new java.util.TreeSet<>();
        codes.addAll(ipv4.keySet());
        codes.addAll(ipv6.keySet());

        List<CountryStatDto> countries = new ArrayList<>();
        for (String code : codes) {
            long ipv4Count = ipv4.getOrDefault(code, 0L);
            long ipv6Count = ipv6.getOrDefault(code, 0L);
            countries.add(new CountryStatDto(
                    code,
                    new Locale("", code).getDisplayCountry(Locale.ENGLISH),
                    ipv4Total == 0 ? 0 : Math.toIntExact(Math.round((ipv4Count * 100.0) / ipv4Total)),
                    ipv6Total == 0 ? 0 : Math.toIntExact(Math.round((ipv6Count * 100.0) / ipv6Total)),
                    ipv4Count,
                    ipv6Count
            ));
        }
        countries.sort(Comparator.comparingInt(CountryStatDto::ipv4Percent)
                .thenComparingInt(CountryStatDto::ipv6Percent)
                .reversed());
        return new ResolutionStatsDto(countries);
    }

    private boolean isCountryCode(String value) {
        return value != null && COUNTRY_CODE.matcher(value).matches() && !Objects.equals(value, "NA");
    }
}
