package com.shadowpinger.hostservice.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class JsonExtractor {

    private final ObjectMapper objectMapper;

    public JsonExtractor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String extract(String payload, String path) {
        if (payload == null || payload.isBlank() || path == null || path.isBlank()) {
            return null;
        }
        try {
            JsonNode current = objectMapper.readTree(payload);
            String normalized = path.startsWith(".") ? path.substring(1) : path;
            for (String segment : normalized.split("\\.")) {
                if (segment.isBlank()) {
                    continue;
                }
                current = resolveSegment(current, segment);
                if (current == null || current.isMissingNode() || current.isNull()) {
                    return null;
                }
            }
            return current.isValueNode() ? current.asText() : current.toString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private JsonNode resolveSegment(JsonNode current, String segment) {
        if (segment.startsWith("[") && segment.endsWith("]") && current.isArray()) {
            int index = Integer.parseInt(segment.substring(1, segment.length() - 1));
            return current.path(index);
        }
        if (segment.contains("[") && segment.endsWith("]")) {
            String field = segment.substring(0, segment.indexOf('['));
            int index = Integer.parseInt(segment.substring(segment.indexOf('[') + 1, segment.length() - 1));
            return current.path(field).path(index);
        }
        return current.path(segment);
    }
}
