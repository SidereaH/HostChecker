package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.exception.BadRequestException;
import com.shadowpinger.hostservice.service.TargetExpansionService;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class DefaultTargetExpansionService implements TargetExpansionService {

    private static final int MAX_EXPANDED_TARGETS = 256;

    @Override
    public List<String> expand(List<String> targets) {
        Set<String> expanded = new LinkedHashSet<>();
        for (String target : targets) {
            if (target == null || target.isBlank()) {
                continue;
            }
            String normalized = target.trim();
            if (normalized.contains("/")) {
                expanded.addAll(expandCidr(normalized));
            } else {
                expanded.add(normalized);
            }
            if (expanded.size() > MAX_EXPANDED_TARGETS) {
                throw new BadRequestException("Too many expanded targets. Limit is " + MAX_EXPANDED_TARGETS);
            }
        }
        return List.copyOf(expanded);
    }

    private List<String> expandCidr(String cidr) {
        try {
            String[] parts = cidr.split("/", 2);
            InetAddress base = InetAddress.getByName(parts[0]);
            int prefix = Integer.parseInt(parts[1]);
            byte[] raw = base.getAddress();
            int totalBits = raw.length * 8;
            int hostBits = totalBits - prefix;
            if (hostBits < 0 || hostBits > 8) {
                throw new BadRequestException("CIDR range too large or invalid: " + cidr);
            }
            BigInteger baseValue = new BigInteger(1, raw).shiftRight(hostBits).shiftLeft(hostBits);
            int size = 1 << hostBits;
            List<String> result = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                BigInteger current = baseValue.add(BigInteger.valueOf(i));
                result.add(InetAddress.getByAddress(toSizedByteArray(current, raw.length)).getHostAddress());
            }
            return result;
        } catch (BadRequestException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BadRequestException("Invalid CIDR target: " + cidr);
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
