package com.shadowpinger.hostservice.util;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class ChartDataBuilder {

    public String toJson(Map<String, Long> data) {
        StringBuilder builder = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Long> entry : data.entrySet()) {
            if (!first) {
                builder.append(',');
            }
            builder.append('"')
                    .append(escape(entry.getKey()))
                    .append('"')
                    .append(':')
                    .append(entry.getValue());
            first = false;
        }
        builder.append('}');
        return builder.toString();
    }

    public Map<String, Long> top(Map<String, Long> source, int limit) {
        return source.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(limit)
                .collect(LinkedHashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), Map::putAll);
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
