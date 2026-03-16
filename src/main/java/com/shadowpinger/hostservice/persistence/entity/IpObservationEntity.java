package com.shadowpinger.hostservice.persistence.entity;

import com.shadowpinger.hostservice.model.AddressFamilySummary;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ip_observations")
public class IpObservationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asn_subnet_id", nullable = false)
    private AsnSubnetEntity asnSubnet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resolve_execution_id", nullable = false)
    private ResolveExecutionEntity resolveExecution;

    @Column(name = "ip", nullable = false, length = 128)
    private String ip;

    @Column(name = "subnet", nullable = false, length = 128)
    private String subnet;

    @Enumerated(EnumType.STRING)
    @Column(name = "family", nullable = false, length = 16)
    private AddressFamilySummary family;

    @Column(name = "resolved_at", nullable = false)
    private Instant resolvedAt;

    @Column(name = "request_group", length = 512)
    private String requestGroup;

    @Column(name = "proxy", length = 128)
    private String proxy;

    @Column(name = "network_interface", length = 128)
    private String networkInterface;

    @OneToMany(mappedBy = "observation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProviderObservationEntity> providerObservations = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public AsnSubnetEntity getAsnSubnet() {
        return asnSubnet;
    }

    public void setAsnSubnet(AsnSubnetEntity asnSubnet) {
        this.asnSubnet = asnSubnet;
    }

    public ResolveExecutionEntity getResolveExecution() {
        return resolveExecution;
    }

    public void setResolveExecution(ResolveExecutionEntity resolveExecution) {
        this.resolveExecution = resolveExecution;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getSubnet() {
        return subnet;
    }

    public void setSubnet(String subnet) {
        this.subnet = subnet;
    }

    public AddressFamilySummary getFamily() {
        return family;
    }

    public void setFamily(AddressFamilySummary family) {
        this.family = family;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public String getRequestGroup() {
        return requestGroup;
    }

    public void setRequestGroup(String requestGroup) {
        this.requestGroup = requestGroup;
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

    public List<ProviderObservationEntity> getProviderObservations() {
        return providerObservations;
    }
}
