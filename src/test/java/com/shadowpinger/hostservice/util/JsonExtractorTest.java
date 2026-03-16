package com.shadowpinger.hostservice.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JsonExtractorTest {

    private final JsonExtractor extractor = new JsonExtractor(new ObjectMapper());

    @Test
    void shouldExtractNestedAndArrayPaths() {
        String json = """
                {"data":{"items":[{"country":"US"}]},"airport":{"country":{"iso":"DE"}}}
                """;

        assertThat(extractor.extract(json, ".data.items[0].country")).isEqualTo("US");
        assertThat(extractor.extract(json, ".airport.country.iso")).isEqualTo("DE");
    }

    @Test
    void shouldReturnNullForInvalidPayloadOrPath() {
        assertThat(extractor.extract("not-json", ".x")).isNull();
        assertThat(extractor.extract("{\"x\":1}", ".missing")).isNull();
        assertThat(extractor.extract(null, ".x")).isNull();
    }
}
