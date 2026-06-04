package com.fhirbridge.repository;

import com.fhirbridge.entity.ConditionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConditionRepository extends JpaRepository<ConditionEntity, Long> {

    boolean existsByEncounterIdAndCode(Long encounterId, String code);

    Page<ConditionEntity> findByPatientId(Long patientId, Pageable pageable);

    Page<ConditionEntity> findByPatientIdAndPractitionerId(Long patientId, Long practitionerId, Pageable pageable);
}
