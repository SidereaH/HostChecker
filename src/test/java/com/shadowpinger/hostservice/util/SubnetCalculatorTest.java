package com.shadowpinger.hostservice.util;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamilySummary;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SubnetCalculatorTest {

    @Test
    void shouldCalculateConfiguredSubnets() {
        IpRegionProperties properties = new IpRegionProperties();
        properties.getStorage().setIpv4PrefixLength(24);
        properties.getStorage().setIpv6PrefixLength(48);
        SubnetCalculator calculator = new SubnetCalculator(properties);

        assertThat(calculator.toSubnet("203.0.113.19", AddressFamilySummary.IPV4)).contains("203.0.113.0/24");
        assertThat(calculator.toSubnet("2001:db8:abcd:12::1", AddressFamilySummary.IPV6)).contains("2001:db8:abcd:0:0:0:0:0/48");
    }

    @Test
    void shouldReturnEmptyForInvalidIp() {
        SubnetCalculator calculator = new SubnetCalculator(new IpRegionProperties());
        assertThat(calculator.toSubnet("bad-ip", AddressFamilySummary.IPV4)).isEmpty();
    }
}
