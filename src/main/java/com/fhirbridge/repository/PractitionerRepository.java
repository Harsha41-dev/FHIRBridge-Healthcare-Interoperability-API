package com.fhirbridge.repository;

import com.fhirbridge.entity.PractitionerEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PractitionerRepository extends JpaRepository<PractitionerEntity, Long> {

    Optional<PractitionerEntity> findByUserId(Long userId);

    Optional<PractitionerEntity> findByIdentifier(String identifier);

    boolean existsByUserId(Long userId);

    boolean existsByIdentifier(String identifier);

    boolean existsByLicenseNumber(String licenseNumber);

    Page<PractitionerEntity> findByActiveTrue(Pageable pageable);

    Page<PractitionerEntity> findByActiveTrueAndSpecializationContainingIgnoreCase(
            String specialization,
            Pageable pageable
    );
}
