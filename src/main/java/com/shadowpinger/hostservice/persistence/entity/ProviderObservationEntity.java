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
@Table(name = "provider_observations")
public class ProviderObservationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "observation_id", nullable = false)
    private IpObservationEntity observation;

    @Column(name = "service", nullable = false, length = 128)
    private String service;

    @Column(name = "group_name", nullable = false, length = 32)
    private String groupName;

    @Column(name = "country_code", length = 16)
    private String countryCode;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "error", length = 256)
    private String error;

    public Long getId() {
        return id;
    }

    public IpObservationEntity getObservation() {
        return observation;
    }

    public void setObservation(IpObservationEntity observation) {
        this.observation = observation;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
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
}
