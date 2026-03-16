package com.shadowpinger.hostservice.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "resolve_executions")
public class ResolveExecutionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "executed_at", nullable = false)
    private Instant executedAt;

    @Column(name = "request_group", nullable = false, length = 32)
    private String requestGroup;

    @Column(name = "ip_v4_only", nullable = false)
    private boolean ipV4Only;

    @Column(name = "ip_v6_only", nullable = false)
    private boolean ipV6Only;

    @Column(name = "timeout_seconds", nullable = false)
    private int timeoutSeconds;

    @Column(name = "request_ipv4", length = 128)
    private String requestIpv4;

    @Column(name = "request_ipv6", length = 128)
    private String requestIpv6;

    @Column(name = "resolved_ipv4", length = 128)
    private String resolvedIpv4;

    @Column(name = "resolved_ipv6", length = 128)
    private String resolvedIpv6;

    @Column(name = "asn", length = 64)
    private String asn;

    @Column(name = "asn_name", length = 255)
    private String asnName;

    @Column(name = "proxy", length = 128)
    private String proxy;

    @Column(name = "network_interface", length = 128)
    private String networkInterface;

    @Column(name = "include_stats", nullable = false)
    private boolean includeStats;

    @Column(name = "include_asn", nullable = false)
    private boolean includeAsn;

    @Column(name = "include_raw", nullable = false)
    private boolean includeRaw;

    @Column(name = "degraded", nullable = false)
    private boolean degraded;

    @OneToMany(mappedBy = "resolveExecution", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<IpObservationEntity> observations = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public Instant getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(Instant executedAt) {
        this.executedAt = executedAt;
    }

    public String getRequestGroup() {
        return requestGroup;
    }

    public void setRequestGroup(String requestGroup) {
        this.requestGroup = requestGroup;
    }

    public boolean isIpV4Only() {
        return ipV4Only;
    }

    public void setIpV4Only(boolean ipV4Only) {
        this.ipV4Only = ipV4Only;
    }

    public boolean isIpV6Only() {
        return ipV6Only;
    }

    public void setIpV6Only(boolean ipV6Only) {
        this.ipV6Only = ipV6Only;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public String getRequestIpv4() {
        return requestIpv4;
    }

    public void setRequestIpv4(String requestIpv4) {
        this.requestIpv4 = requestIpv4;
    }

    public String getRequestIpv6() {
        return requestIpv6;
    }

    public void setRequestIpv6(String requestIpv6) {
        this.requestIpv6 = requestIpv6;
    }

    public String getResolvedIpv4() {
        return resolvedIpv4;
    }

    public void setResolvedIpv4(String resolvedIpv4) {
        this.resolvedIpv4 = resolvedIpv4;
    }

    public String getResolvedIpv6() {
        return resolvedIpv6;
    }

    public void setResolvedIpv6(String resolvedIpv6) {
        this.resolvedIpv6 = resolvedIpv6;
    }

    public String getAsn() {
        return asn;
    }

    public void setAsn(String asn) {
        this.asn = asn;
    }

    public String getAsnName() {
        return asnName;
    }

    public void setAsnName(String asnName) {
        this.asnName = asnName;
    }

    public String getProxy() {
        return proxy;
    }

    public void setProxy(String proxy) {
        this.proxy = proxy;
    }

    public String getNetworkInterface() {
        return networkInterface;
    }

    public void setNetworkInterface(String networkInterface) {
        this.networkInterface = networkInterface;
    }

    public boolean isIncludeStats() {
        return includeStats;
    }

    public void setIncludeStats(boolean includeStats) {
        this.includeStats = includeStats;
    }

    public boolean isIncludeAsn() {
        return includeAsn;
    }

    public void setIncludeAsn(boolean includeAsn) {
        this.includeAsn = includeAsn;
    }

    public boolean isIncludeRaw() {
        return includeRaw;
    }

    public void setIncludeRaw(boolean includeRaw) {
        this.includeRaw = includeRaw;
    }

    public boolean isDegraded() {
        return degraded;
    }

    public void setDegraded(boolean degraded) {
        this.degraded = degraded;
    }

    public List<IpObservationEntity> getObservations() {
        return observations;
    }
}
