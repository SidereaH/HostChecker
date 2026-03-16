package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.service.ReachabilityService;
import org.springframework.stereotype.Service;

import java.net.InetAddress;

@Service
public class InetReachabilityService implements ReachabilityService {

    @Override
    public boolean isReachable(String ip, int timeoutMillis) {
        try {
            return InetAddress.getByName(ip).isReachable(timeoutMillis);
        } catch (Exception exception) {
            return false;
        }
    }
}
