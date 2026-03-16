package com.shadowpinger.hostservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class HostServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(HostServiceApplication.class, args);
    }
}
