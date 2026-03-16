package com.shadowpinger.hostservice.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "asn_scan_probes")
public class AsnScanProbeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_execution_id", nullable = false)
    private AsnScanExecutionEntity scanExecution;

    @Column(name = "subnet", nullable = false, length = 128)
    private String subnet;

    @Column(name = "sample_ip", nullable = false, length = 128)
    private String sampleIp;

    @Column(name = "family", nullable = false, length = 16)
    private String family;

    @Column(name = "reachable", nullable = false)
    private boolean reachable;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "error", length = 256)
    private String error;

    @Column(name = "resolve_execution_id")
    private Long resolveExecutionId;

    @Column(name = "observed_asn", length = 64)
    private String observedAsn;

    @Column(name = "observed_asn_name", length = 255)
    private String observedAsnName;

    @Column(name = "completed_at")
    private Instant completedAt;

    public Long getId() {
        return id;
    }

    public AsnScanExecutionEntity getScanExecution() {
        return scanExecution;
    }

    public void setScanExecution(AsnScanExecutionEntity scanExecution) {
        this.scanExecution = scanExecution;
    }

    public String getSubnet() {
        return subnet;
    }

    public void setSubnet(String subnet) {
        this.subnet = subnet;
    }

    public String getSampleIp() {
        return sampleIp;
    }

    public void setSampleIp(String sampleIp) {
        this.sampleIp = sampleIp;
    }

    public String getFamily() {
        return family;
    }

    public void setFamily(String family) {
        this.family = family;
    }

    public boolean isReachable() {
        return reachable;
    }

    public void setReachable(boolean reachable) {
        this.reachable = reachable;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public Long getResolveExecutionId() {
        return resolveExecutionId;
    }

    public void setResolveExecutionId(Long resolveExecutionId) {
        this.resolveExecutionId = resolveExecutionId;
    }

    public String getObservedAsn() {
        return observedAsn;
    }

    public void setObservedAsn(String observedAsn) {
        this.observedAsn = observedAsn;
    }

    public String getObservedAsnName() {
        return observedAsnName;
    }

    public void setObservedAsnName(String observedAsnName) {
        this.observedAsnName = observedAsnName;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
