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
@Table(name = "asn_scan_executions")
public class AsnScanExecutionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asn", nullable = false, length = 64)
    private String asn;

    @Column(name = "asn_name", length = 255)
    private String asnName;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "prefix_count", nullable = false)
    private int prefixCount;

    @Column(name = "scanned_count", nullable = false)
    private int scannedCount;

    @Column(name = "reachable_count", nullable = false)
    private int reachableCount;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @OneToMany(mappedBy = "scanExecution", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AsnScanProbeEntity> probes = new ArrayList<>();

    public Long getId() {
        return id;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getPrefixCount() {
        return prefixCount;
    }

    public void setPrefixCount(int prefixCount) {
        this.prefixCount = prefixCount;
    }

    public int getScannedCount() {
        return scannedCount;
    }

    public void setScannedCount(int scannedCount) {
        this.scannedCount = scannedCount;
    }

    public int getReachableCount() {
        return reachableCount;
    }

    public void setReachableCount(int reachableCount) {
        this.reachableCount = reachableCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(int failedCount) {
        this.failedCount = failedCount;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public List<AsnScanProbeEntity> getProbes() {
        return probes;
    }
}
