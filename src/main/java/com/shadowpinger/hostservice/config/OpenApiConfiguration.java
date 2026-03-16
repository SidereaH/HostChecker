package com.shadowpinger.hostservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    OpenAPI ipRegionOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("IP Region API")
                        .description("Production-ready IP geolocation aggregation service")
                        .version("v1"));
    }
}
