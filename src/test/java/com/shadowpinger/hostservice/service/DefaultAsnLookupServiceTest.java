package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.service.impl.DefaultAsnLookupService;
import com.shadowpinger.hostservice.util.JsonExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultAsnLookupServiceTest {

    @Test
    void shouldUseBackupSourceWhenPrimaryPayloadIsIncomplete() {
        IpRegionProperties properties = new IpRegionProperties();
        properties.setUserAgent("test");
        properties.getAsn().getPrimary().setUrl("https://primary/{ip}");
        properties.getAsn().getPrimary().setAsnPath(".ASN.AutonomousSystemNumber");
        properties.getAsn().getPrimary().setAsnNamePath(".ASN.AutonomousSystemOrganization");
        properties.getAsn().getBackup().setUrl("https://backup/{ip}");
        properties.getAsn().getBackup().setAsnPath(".asn");
        properties.getAsn().getBackup().setAsnNamePath(".organization.name");

        ProviderHttpClient client = request -> {
            if (request.url().startsWith("https://primary")) {
                return new ProviderExecutionOutcome("{\"ASN\":{\"AutonomousSystemNumber\":null}}", LookupStatus.SUCCESS, null, "{}");
            }
            return new ProviderExecutionOutcome("{\"asn\":\"12345\",\"organization\":{\"name\":\"Example ISP\"}}", LookupStatus.SUCCESS, null, "{}");
        };

        var service = new DefaultAsnLookupService(properties, client, new JsonExtractor(new com.fasterxml.jackson.databind.ObjectMapper()));
        var request = new TargetIpLookupRequest("1.1.1.1", null, 6, null, null, true, true, false);

        var info = service.resolve("1.1.1.1", null, request).block(Duration.ofSeconds(1));

        assertThat(info.asn()).isEqualTo("12345");
        assertThat(info.asnName()).isEqualTo("Example ISP");
        assertThat(info.source()).isEqualTo("backup");
    }
}
