package com.shadowpinger.hostservice.persistence.repository;

import com.shadowpinger.hostservice.persistence.entity.AsnScanExecutionEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AsnScanExecutionRepository extends JpaRepository<AsnScanExecutionEntity, Long> {

    @EntityGraph(attributePaths = "probes")
    List<AsnScanExecutionEntity> findAllByOrderByStartedAtDesc();

    @EntityGraph(attributePaths = "probes")
    Optional<AsnScanExecutionEntity> findWithProbesById(Long id);
}
