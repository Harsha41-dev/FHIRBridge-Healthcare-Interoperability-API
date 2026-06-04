package com.fhirbridge.repository;

import com.fhirbridge.entity.EncounterEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EncounterRepository extends JpaRepository<EncounterEntity, Long> {

    boolean existsByIdentifier(String identifier);

    boolean existsByAppointmentId(Long appointmentId);

    Optional<EncounterEntity> findByAppointmentId(Long appointmentId);

    Page<EncounterEntity> findByPatientId(Long patientId, Pageable pageable);

    Page<EncounterEntity> findByPatientIdAndPractitionerId(Long patientId, Long practitionerId, Pageable pageable);
}
