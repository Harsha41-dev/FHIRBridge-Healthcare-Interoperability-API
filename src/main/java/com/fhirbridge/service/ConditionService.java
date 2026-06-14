package com.fhirbridge.service;

import com.fhirbridge.dto.CreateConditionRequest;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.ConditionEntity;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.Role;
import com.fhirbridge.exception.BadRequestException;
import com.fhirbridge.exception.ResourceNotFoundException;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.ConditionResponse;
import com.fhirbridge.mapper.BundleMapper;
import com.fhirbridge.mapper.ConditionMapper;
import com.fhirbridge.repository.ConditionRepository;
import com.fhirbridge.repository.EncounterRepository;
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
public class ConditionService {

    private final ConditionRepository conditionRepository;
    private final EncounterRepository encounterRepository;
    private final PatientRepository patientRepository;
    private final AuthorizationService authorizationService;
    private final ConditionMapper conditionMapper;
    private final BundleMapper bundleMapper;
    private final AuditService auditService;

    public ConditionService(
            ConditionRepository conditionRepository,
            EncounterRepository encounterRepository,
            PatientRepository patientRepository,
            AuthorizationService authorizationService,
            ConditionMapper conditionMapper,
            BundleMapper bundleMapper,
            AuditService auditService
    ) {
        this.conditionRepository = conditionRepository;
        this.encounterRepository = encounterRepository;
        this.patientRepository = patientRepository;
        this.authorizationService = authorizationService;
        this.conditionMapper = conditionMapper;
        this.bundleMapper = bundleMapper;
        this.auditService = auditService;
    }

    @Transactional
    public ConditionResponse createCondition(CreateConditionRequest request, CustomUserDetails userDetails) {
        EncounterEntity encounter = encounterRepository.findById(request.getEncounterId())
                .orElseThrow(() -> new ResourceNotFoundException("Encounter not found"));

        validateEncounterIsOpen(encounter);
        authorizationService.requireClinicalRecordWriteAccess(
                userDetails,
                encounter.getPatient().getId(),
                encounter.getPractitioner().getId()
        );

        ConditionEntity condition = new ConditionEntity();
        condition.setPatient(encounter.getPatient());
        condition.setEncounter(encounter);
        condition.setPractitioner(encounter.getPractitioner());
        condition.setCode(request.getCode().trim());
        condition.setDisplay(request.getDisplay().trim());
        condition.setClinicalStatus(request.getClinicalStatus());
        condition.setVerificationStatus(request.getVerificationStatus());
        condition.setRecordedDate(LocalDateTime.now());

        ConditionEntity savedCondition = conditionRepository.save(condition);
        auditService.log(userDetails, AuditAction.CONDITION_CREATED, "Condition", savedCondition.getId());
        return conditionMapper.toFhirResponse(savedCondition);
    }

    @Transactional
    public ConditionResponse getConditionById(Long id, CustomUserDetails userDetails) {
        ConditionEntity condition = conditionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Condition not found"));

        authorizationService.requireClinicalRecordReadAccess(
                userDetails,
                condition.getPatient().getId(),
                condition.getPractitioner().getId()
        );

        auditService.log(userDetails, AuditAction.CONDITION_READ, "Condition", condition.getId());
        return conditionMapper.toFhirResponse(condition);
    }

    @Transactional(readOnly = true)
    public BundleResponse<ConditionResponse> listConditionsByPatient(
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
        Page<ConditionEntity> conditions;

        if (userDetails.getRole() == Role.ADMIN) {
            conditions = conditionRepository.findByPatientId(patientId, pageable);
        } else if (userDetails.getRole() == Role.CLINICIAN) {
            authorizationService.requirePatientAccess(userDetails, patientId);
            Long practitionerId = authorizationService.requireCurrentPractitionerId(userDetails);
            conditions = conditionRepository.findByPatientIdAndPractitionerId(patientId, practitionerId, pageable);
        } else {
            authorizationService.requirePatientAccess(userDetails, patientId);
            conditions = conditionRepository.findByPatientId(patientId, pageable);
        }

        return bundleMapper.toSearchset(conditions.map(conditionMapper::toFhirResponse));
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
                Sort.by("recordedDate").descending().and(Sort.by("id").descending())
        );
    }
}
