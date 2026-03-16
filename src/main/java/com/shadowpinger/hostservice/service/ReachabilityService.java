package com.shadowpinger.hostservice.service;

public interface ReachabilityService {

    boolean isReachable(String ip, int timeoutMillis);
}
