package com.shadowpinger.hostservice.persistence.repository;

import com.shadowpinger.hostservice.persistence.entity.IpObservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IpObservationRepository extends JpaRepository<IpObservationEntity, Long> {

    List<IpObservationEntity> findByAsnSubnet_AsnContainingIgnoreCase(String asn);

    List<IpObservationEntity> findBySubnetContainingIgnoreCase(String subnet);

    List<IpObservationEntity> findByIpContainingIgnoreCase(String ip);

    List<IpObservationEntity> findByAsnSubnet_AsnContainingIgnoreCaseAndIpContainingIgnoreCase(String asn, String ip);

    List<IpObservationEntity> findBySubnetContainingIgnoreCaseAndIpContainingIgnoreCase(String subnet, String ip);

    List<IpObservationEntity> findByAsnSubnet_AsnContainingIgnoreCaseAndSubnetContainingIgnoreCase(String asn, String subnet);

    List<IpObservationEntity> findByAsnSubnet_AsnContainingIgnoreCaseAndSubnetContainingIgnoreCaseAndIpContainingIgnoreCase(String asn, String subnet, String ip);

    List<IpObservationEntity> findByResolveExecution_IdOrderByResolvedAtDesc(Long resolveExecutionId);
}
