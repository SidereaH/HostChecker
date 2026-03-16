package com.shadowpinger.hostservice.util;

import com.shadowpinger.hostservice.config.IpRegionProperties;
import com.shadowpinger.hostservice.model.AddressFamilySummary;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.net.InetAddress;
import java.util.Optional;

@Component
public class SubnetCalculator {

    private final IpRegionProperties properties;

    public SubnetCalculator(IpRegionProperties properties) {
        this.properties = properties;
    }

    public Optional<String> toSubnet(String ip, AddressFamilySummary family) {
        if (ip == null || ip.isBlank()) {
            return Optional.empty();
        }
        try {
            InetAddress address = InetAddress.getByName(ip);
            byte[] raw = address.getAddress();
            int totalBits = raw.length * 8;
            int prefixLength = family == AddressFamilySummary.IPV4
                    ? properties.getStorage().getIpv4PrefixLength()
                    : properties.getStorage().getIpv6PrefixLength();
            int shift = totalBits - prefixLength;
            BigInteger value = new BigInteger(1, raw);
            BigInteger subnetValue = shift == 0 ? value : value.shiftRight(shift).shiftLeft(shift);
            byte[] subnetBytes = toSizedByteArray(subnetValue, raw.length);
            return Optional.of(InetAddress.getByAddress(subnetBytes).getHostAddress() + "/" + prefixLength);
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    private byte[] toSizedByteArray(BigInteger value, int size) {
        byte[] source = value.toByteArray();
        byte[] result = new byte[size];
        int copyLength = Math.min(source.length, size);
        System.arraycopy(source, source.length - copyLength, result, size - copyLength, copyLength);
        return result;
    }
}
