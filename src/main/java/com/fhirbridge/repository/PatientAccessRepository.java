package com.fhirbridge.repository;

import com.fhirbridge.entity.PatientAccess;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientAccessRepository extends JpaRepository<PatientAccess, Long> {

    boolean existsByUserIdAndPatientId(Long userId, Long patientId);
}
