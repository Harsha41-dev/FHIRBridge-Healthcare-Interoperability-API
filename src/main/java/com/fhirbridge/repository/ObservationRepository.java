package com.fhirbridge.repository;

import com.fhirbridge.entity.ObservationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObservationRepository extends JpaRepository<ObservationEntity, Long> {

    boolean existsByEncounterIdAndCode(Long encounterId, String code);

    Page<ObservationEntity> findByPatientId(Long patientId, Pageable pageable);

    Page<ObservationEntity> findByPatientIdAndPractitionerId(Long patientId, Long practitionerId, Pageable pageable);
}
