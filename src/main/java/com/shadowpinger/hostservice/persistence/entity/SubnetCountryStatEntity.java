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

@Entity
@Table(name = "asn_subnet_country_stats")
public class SubnetCountryStatEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asn_subnet_id", nullable = false)
    private AsnSubnetEntity asnSubnet;

    @Column(name = "country_code", nullable = false, length = 8)
    private String countryCode;

    @Column(name = "country_name", nullable = false)
    private String countryName;

    @Column(name = "hit_count", nullable = false)
    private long hitCount;

    public Long getId() {
        return id;
    }

    public AsnSubnetEntity getAsnSubnet() {
        return asnSubnet;
    }

    public void setAsnSubnet(AsnSubnetEntity asnSubnet) {
        this.asnSubnet = asnSubnet;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getCountryName() {
        return countryName;
    }

    public void setCountryName(String countryName) {
        this.countryName = countryName;
    }

    public long getHitCount() {
        return hitCount;
    }

    public void setHitCount(long hitCount) {
        this.hitCount = hitCount;
    }
}
