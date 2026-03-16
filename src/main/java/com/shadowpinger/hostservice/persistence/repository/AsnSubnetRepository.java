package com.shadowpinger.hostservice.persistence.repository;

import com.shadowpinger.hostservice.model.AddressFamilySummary;
import com.shadowpinger.hostservice.persistence.entity.AsnSubnetEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AsnSubnetRepository extends JpaRepository<AsnSubnetEntity, Long> {

    Optional<AsnSubnetEntity> findByAsnAndSubnetAndFamily(String asn, String subnet, AddressFamilySummary family);

    List<AsnSubnetEntity> findByAsnContainingIgnoreCase(String asn);

    List<AsnSubnetEntity> findBySubnetContainingIgnoreCase(String subnet);

    List<AsnSubnetEntity> findByAsnContainingIgnoreCaseAndSubnetContainingIgnoreCase(String asn, String subnet);

    List<AsnSubnetEntity> findByAsnAndSubnetContainingIgnoreCase(String asn, String subnet);
}
