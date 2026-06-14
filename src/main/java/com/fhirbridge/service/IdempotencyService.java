package com.fhirbridge.service;

import com.fhirbridge.entity.IdempotencyKeyEntity;
import com.fhirbridge.entity.User;
import com.fhirbridge.repository.IdempotencyKeyRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class IdempotencyService {

    private final IdempotencyKeyRepository idempotencyKeyRepository;

    public IdempotencyService(IdempotencyKeyRepository idempotencyKeyRepository) {
        this.idempotencyKeyRepository = idempotencyKeyRepository;
    }

    public Optional<IdempotencyKeyEntity> findExisting(
            Long userId,
            String idempotencyKey,
            String resourceType
    ) {
        return idempotencyKeyRepository.findByUserIdAndIdempotencyKeyAndResourceType(
                userId,
                idempotencyKey,
                resourceType
        );
    }

    public IdempotencyKeyEntity saveKey(
            String idempotencyKey,
            User user,
            String resourceType,
            Long resourceId
    ) {
        IdempotencyKeyEntity entity = new IdempotencyKeyEntity();
        entity.setIdempotencyKey(idempotencyKey);
        entity.setUser(user);
        entity.setResourceType(resourceType);
        entity.setResourceId(resourceId);
        return idempotencyKeyRepository.save(entity);
    }
}
