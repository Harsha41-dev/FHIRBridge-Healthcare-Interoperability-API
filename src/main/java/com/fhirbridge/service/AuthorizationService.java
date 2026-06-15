package com.fhirbridge.service;

import com.fhirbridge.entity.Role;
import com.fhirbridge.repository.PatientAccessRepository;
import com.fhirbridge.repository.PractitionerRepository;
import com.fhirbridge.security.CustomUserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class AuthorizationService {

    private final PatientAccessRepository patientAccessRepository;
    private final PractitionerRepository practitionerRepository;

    public AuthorizationService(
            PatientAccessRepository patientAccessRepository,
            PractitionerRepository practitionerRepository
    ) {
        this.patientAccessRepository = patientAccessRepository;
        this.practitionerRepository = practitionerRepository;
    }

    public void requirePatientAccess(CustomUserDetails userDetails, Long patientId) {
        if (userDetails == null) {
            throw new AccessDeniedException("Access denied");
        }

        if (userDetails.getRole() == Role.ADMIN) {
            return;
        }

        boolean hasAccess = patientAccessRepository.existsByUserIdAndPatientId(userDetails.getId(), patientId);
        if (!hasAccess) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireClinicalRecordReadAccess(CustomUserDetails userDetails, Long patientId, Long practitionerId) {
        if (userDetails == null) {
            throw new AccessDeniedException("Access denied");
        }

        if (userDetails.getRole() == Role.ADMIN) {
            return;
        }

        requirePatientAccess(userDetails, patientId);

        if (userDetails.getRole() == Role.CLINICIAN) {
            requireOwnPractitioner(userDetails, practitionerId);
        }
    }

    public void requireClinicalRecordWriteAccess(CustomUserDetails userDetails, Long patientId, Long practitionerId) {
        if (userDetails == null || userDetails.getRole() != Role.CLINICIAN) {
            throw new AccessDeniedException("Access denied");
        }

        requirePatientAccess(userDetails, patientId);
        requireOwnPractitioner(userDetails, practitionerId);
    }

    public Long requireCurrentPractitionerId(CustomUserDetails userDetails) {
        if (userDetails == null || userDetails.getRole() != Role.CLINICIAN) {
            throw new AccessDeniedException("Access denied");
        }

        return practitionerRepository.findByUserId(userDetails.getId())
                .orElseThrow(() -> new AccessDeniedException("Access denied"))
                .getId();
    }

    public void requireOwnPractitioner(CustomUserDetails userDetails, Long practitionerId) {
        Long currentPractitionerId = requireCurrentPractitionerId(userDetails);
        if (!currentPractitionerId.equals(practitionerId)) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
