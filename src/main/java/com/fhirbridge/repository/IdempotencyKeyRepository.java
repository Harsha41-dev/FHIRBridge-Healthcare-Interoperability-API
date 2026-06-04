package com.fhirbridge.repository;

import com.fhirbridge.entity.IdempotencyKeyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKeyEntity, Long> {

    Optional<IdempotencyKeyEntity> findByUserIdAndIdempotencyKeyAndResourceType(
            Long userId,
            String idempotencyKey,
            String resourceType
    );
}
