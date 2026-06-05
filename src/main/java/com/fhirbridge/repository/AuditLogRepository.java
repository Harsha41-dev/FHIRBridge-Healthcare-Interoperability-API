package com.fhirbridge.repository;

import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.AuditLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, Long> {

    Page<AuditLogEntity> findByAction(AuditAction action, Pageable pageable);

    Page<AuditLogEntity> findByResourceTypeIgnoreCase(String resourceType, Pageable pageable);

    Page<AuditLogEntity> findByActionAndResourceTypeIgnoreCase(
            AuditAction action,
            String resourceType,
            Pageable pageable
    );
}
