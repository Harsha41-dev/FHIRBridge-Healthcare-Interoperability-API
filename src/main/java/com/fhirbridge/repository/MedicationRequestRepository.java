package com.fhirbridge.repository;

import com.fhirbridge.entity.MedicationRequestEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicationRequestRepository extends JpaRepository<MedicationRequestEntity, Long> {

    boolean existsByEncounterIdAndMedicationIgnoreCase(Long encounterId, String medication);

    Page<MedicationRequestEntity> findByPatientId(Long patientId, Pageable pageable);

    Page<MedicationRequestEntity> findByPatientIdAndPractitionerId(Long patientId, Long practitionerId, Pageable pageable);
}
