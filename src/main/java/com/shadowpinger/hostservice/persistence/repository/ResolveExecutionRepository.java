package com.shadowpinger.hostservice.persistence.repository;

import com.shadowpinger.hostservice.persistence.entity.ResolveExecutionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResolveExecutionRepository extends JpaRepository<ResolveExecutionEntity, Long> {
}
