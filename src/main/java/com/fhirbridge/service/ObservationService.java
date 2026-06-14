package com.fhirbridge.service;

import com.fhirbridge.dto.CreateObservationRequest;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.ObservationEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.exception.BadRequestException;
import com.fhirbridge.exception.ResourceNotFoundException;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.ObservationResponse;
import com.fhirbridge.mapper.BundleMapper;
import com.fhirbridge.mapper.ObservationMapper;
import com.fhirbridge.repository.EncounterRepository;
import com.fhirbridge.repository.ObservationRepository;
import com.fhirbridge.repository.PatientRepository;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.util.PageableUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ObservationService {

    private final ObservationRepository observationRepository;
    private final EncounterRepository encounterRepository;
    private final PatientRepository patientRepository;
    private final AuthorizationService authorizationService;
    private final ObservationMapper observationMapper;
    private final BundleMapper bundleMapper;
    private final AuditService auditService;

    public ObservationService(
            ObservationRepository observationRepository,
            EncounterRepository encounterRepository,
            PatientRepository patientRepository,
            AuthorizationService authorizationService,
            ObservationMapper observationMapper,
            BundleMapper bundleMapper,
            AuditService auditService
    ) {
        this.observationRepository = observationRepository;
        this.encounterRepository = encounterRepository;
        this.patientRepository = patientRepository;
        this.authorizationService = authorizationService;
        this.observationMapper = observationMapper;
        this.bundleMapper = bundleMapper;
        this.auditService = auditService;
    }

    @Transactional
    public ObservationResponse createObservation(CreateObservationRequest request, CustomUserDetails userDetails) {
        EncounterEntity encounter = encounterRepository.findById(request.getEncounterId())
                .orElseThrow(() -> new ResourceNotFoundException("Encounter not found"));

        validateEncounterIsOpen(encounter);
        authorizationService.requireClinicalRecordWriteAccess(
                userDetails,
                encounter.getPatient().getId(),
                encounter.getPractitioner().getId()
        );

        ObservationEntity observation = new ObservationEntity();
        observation.setPatient(encounter.getPatient());
        observation.setEncounter(encounter);
        observation.setPractitioner(encounter.getPractitioner());
        observation.setCode(request.getCode().trim());
        observation.setDisplay(request.getDisplay().trim());
        observation.setValue(request.getValue());
        observation.setUnit(request.getUnit().trim());
        observation.setStatus(request.getStatus());
        observation.setEffectiveDateTime(LocalDateTime.now());

        ObservationEntity savedObservation = observationRepository.save(observation);
        auditService.log(userDetails, AuditAction.OBSERVATION_CREATED, "Observation", savedObservation.getId());
        return observationMapper.toFhirResponse(savedObservation);
    }

    @Transactional
    public ObservationResponse getObservationById(Long id, CustomUserDetails userDetails) {
        ObservationEntity observation = observationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Observation not found"));

        authorizationService.requireClinicalRecordReadAccess(
                userDetails,
                observation.getPatient().getId(),
                observation.getPractitioner().getId()
        );

        auditService.log(userDetails, AuditAction.OBSERVATION_READ, "Observation", observation.getId());
        return observationMapper.toFhirResponse(observation);
    }

    @Transactional(readOnly = true)
    public BundleResponse<ObservationResponse> listObservationsByPatient(
            Long patientId,
            int page,
            int size,
            CustomUserDetails userDetails
    ) {
        requireAuthenticatedUser(userDetails);

        if (patientId == null) {
            throw new BadRequestException("patient query parameter is required");
        }

        patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        Pageable pageable = pageable(page, size);
        Page<ObservationEntity> observations;

        if (userDetails.getRole() == Role.ADMIN) {
            observations = observationRepository.findByPatientId(patientId, pageable);
        } else if (userDetails.getRole() == Role.CLINICIAN) {
            authorizationService.requirePatientAccess(userDetails, patientId);
            Long practitionerId = authorizationService.requireCurrentPractitionerId(userDetails);
            observations = observationRepository.findByPatientIdAndPractitionerId(patientId, practitionerId, pageable);
        } else {
            authorizationService.requirePatientAccess(userDetails, patientId);
            observations = observationRepository.findByPatientId(patientId, pageable);
        }

        return bundleMapper.toSearchset(observations.map(observationMapper::toFhirResponse));
    }

    private void validateEncounterIsOpen(EncounterEntity encounter) {
        if (encounter.getStatus() != EncounterStatus.IN_PROGRESS) {
            throw new BadRequestException("Clinical records can only be added to an IN_PROGRESS encounter");
        }
    }

    private void requireAuthenticatedUser(CustomUserDetails userDetails) {
        if (userDetails == null) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private Pageable pageable(int page, int size) {
        return PageableUtil.of(
                page,
                size,
                Sort.by("effectiveDateTime").descending().and(Sort.by("id").descending())
        );
    }
}
