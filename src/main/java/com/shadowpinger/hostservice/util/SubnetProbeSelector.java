package com.shadowpinger.hostservice.util;

import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.net.InetAddress;
import java.util.Optional;

@Component
public class SubnetProbeSelector {

    public Optional<String> pickProbeIp(String cidr) {
        if (cidr == null || cidr.isBlank() || !cidr.contains("/")) {
            return Optional.empty();
        }
        try {
            String[] parts = cidr.split("/", 2);
            InetAddress base = InetAddress.getByName(parts[0]);
            int prefix = Integer.parseInt(parts[1]);
            byte[] raw = base.getAddress();
            int totalBits = raw.length * 8;
            int hostBits = totalBits - prefix;
            if (hostBits < 0) {
                return Optional.empty();
            }
            BigInteger network = new BigInteger(1, raw).shiftRight(hostBits).shiftLeft(hostBits);
            BigInteger probe = hostBits == 0 ? network : network.add(BigInteger.ONE);
            return Optional.of(InetAddress.getByAddress(toSizedByteArray(probe, raw.length)).getHostAddress());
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
