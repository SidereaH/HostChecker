package com.shadowpinger.hostservice.persistence.entity;

import com.shadowpinger.hostservice.model.AddressFamilySummary;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "asn_subnets")
public class AsnSubnetEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asn", nullable = false, length = 64)
    private String asn;

    @Column(name = "asn_name", nullable = false)
    private String asnName;

    @Column(name = "subnet", nullable = false, length = 128)
    private String subnet;

    @Enumerated(EnumType.STRING)
    @Column(name = "family", nullable = false, length = 16)
    private AddressFamilySummary family;

    @Column(name = "observation_count", nullable = false)
    private long observationCount;

    @Column(name = "first_seen_at", nullable = false)
    private Instant firstSeenAt;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    @OneToMany(mappedBy = "asnSubnet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SubnetCountryStatEntity> countryStats = new ArrayList<>();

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

    public long getObservationCount() {
        return observationCount;
    }

    public void setObservationCount(long observationCount) {
        this.observationCount = observationCount;
    }

    public Instant getFirstSeenAt() {
        return firstSeenAt;
    }

    public void setFirstSeenAt(Instant firstSeenAt) {
        this.firstSeenAt = firstSeenAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void setLastSeenAt(Instant lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }

    public List<SubnetCountryStatEntity> getCountryStats() {
        return countryStats;
    }
}
