package com.shadowpinger.hostservice.persistence.repository;

import com.shadowpinger.hostservice.persistence.entity.AsnScanProbeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsnScanProbeRepository extends JpaRepository<AsnScanProbeEntity, Long> {
}
