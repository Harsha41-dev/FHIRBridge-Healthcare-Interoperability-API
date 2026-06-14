package com.fhirbridge.service;

import com.fhirbridge.dto.CreateMedicationRequestRequest;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.IdempotencyKeyEntity;
import com.fhirbridge.entity.MedicationRequestEntity;
import com.fhirbridge.entity.MedicationRequestStatus;
import com.fhirbridge.entity.Role;
import com.fhirbridge.exception.BadRequestException;
import com.fhirbridge.exception.ConflictException;
import com.fhirbridge.exception.ResourceNotFoundException;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.MedicationRequestResponse;
import com.fhirbridge.mapper.BundleMapper;
import com.fhirbridge.mapper.MedicationRequestMapper;
import com.fhirbridge.repository.EncounterRepository;
import com.fhirbridge.repository.MedicationRequestRepository;
import com.fhirbridge.repository.PatientRepository;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.util.PageableUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class MedicationRequestService {

    private static final String MEDICATION_REQUEST_RESOURCE_TYPE = "MedicationRequest";
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 128;

    private final MedicationRequestRepository medicationRequestRepository;
    private final EncounterRepository encounterRepository;
    private final PatientRepository patientRepository;
    private final AuthorizationService authorizationService;
    private final IdempotencyService idempotencyService;
    private final MedicationRequestMapper medicationRequestMapper;
    private final BundleMapper bundleMapper;
    private final AuditService auditService;

    public MedicationRequestService(
            MedicationRequestRepository medicationRequestRepository,
            EncounterRepository encounterRepository,
            PatientRepository patientRepository,
            AuthorizationService authorizationService,
            IdempotencyService idempotencyService,
            MedicationRequestMapper medicationRequestMapper,
            BundleMapper bundleMapper,
            AuditService auditService
    ) {
        this.medicationRequestRepository = medicationRequestRepository;
        this.encounterRepository = encounterRepository;
        this.patientRepository = patientRepository;
        this.authorizationService = authorizationService;
        this.idempotencyService = idempotencyService;
        this.medicationRequestMapper = medicationRequestMapper;
        this.bundleMapper = bundleMapper;
        this.auditService = auditService;
    }

    @Transactional
    public MedicationRequestResponse createMedicationRequest(
            CreateMedicationRequestRequest request,
            CustomUserDetails userDetails
    ) {
        return createMedicationRequest(request, userDetails, null).response();
    }

    @Transactional
    public MedicationRequestCreateResult createMedicationRequest(
            CreateMedicationRequestRequest request,
            CustomUserDetails userDetails,
            String idempotencyKeyHeader
    ) {
        String idempotencyKey = normalizeIdempotencyKey(idempotencyKeyHeader);

        if (idempotencyKey != null) {
            requireAuthenticatedUser(userDetails);
            IdempotencyKeyEntity existingKey = idempotencyService.findExisting(
                    userDetails.getId(),
                    idempotencyKey,
                    MEDICATION_REQUEST_RESOURCE_TYPE
            ).orElse(null);

            if (existingKey != null) {
                return new MedicationRequestCreateResult(
                        loadExistingMedicationRequestForReplay(existingKey.getResourceId(), userDetails),
                        true
                );
            }
        }

        MedicationRequestEntity medicationRequest = createMedicationRequestEntity(request, userDetails);
        MedicationRequestResponse response = medicationRequestMapper.toFhirResponse(medicationRequest);

        if (idempotencyKey != null) {
            saveIdempotencyKey(idempotencyKey, userDetails, medicationRequest.getId());
        }

        auditService.log(
                userDetails,
                AuditAction.MEDICATION_REQUEST_CREATED,
                MEDICATION_REQUEST_RESOURCE_TYPE,
                medicationRequest.getId()
        );
        return new MedicationRequestCreateResult(response, false);
    }

    private MedicationRequestEntity createMedicationRequestEntity(
            CreateMedicationRequestRequest request,
            CustomUserDetails userDetails
    ) {
        EncounterEntity encounter = encounterRepository.findById(request.getEncounterId())
                .orElseThrow(() -> new ResourceNotFoundException("Encounter not found"));

        validateEncounterIsOpen(encounter);
        authorizationService.requireClinicalRecordWriteAccess(
                userDetails,
                encounter.getPatient().getId(),
                encounter.getPractitioner().getId()
        );

        MedicationRequestEntity medicationRequest = new MedicationRequestEntity();
        medicationRequest.setPatient(encounter.getPatient());
        medicationRequest.setEncounter(encounter);
        medicationRequest.setPractitioner(encounter.getPractitioner());
        medicationRequest.setMedication(request.getMedication().trim());
        medicationRequest.setDosage(request.getDosage().trim());
        medicationRequest.setFrequency(request.getFrequency().trim());
        medicationRequest.setDuration(request.getDuration().trim());
        medicationRequest.setInstructions(trimOptional(request.getInstructions()));
        medicationRequest.setStatus(MedicationRequestStatus.ACTIVE);
        medicationRequest.setAuthoredOn(LocalDateTime.now());

        return medicationRequestRepository.save(medicationRequest);
    }

    @Transactional
    public MedicationRequestResponse getMedicationRequestById(Long id, CustomUserDetails userDetails) {
        MedicationRequestEntity medicationRequest = medicationRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MedicationRequest not found"));

        authorizationService.requireClinicalRecordReadAccess(
                userDetails,
                medicationRequest.getPatient().getId(),
                medicationRequest.getPractitioner().getId()
        );

        auditService.log(
                userDetails,
                AuditAction.MEDICATION_REQUEST_READ,
                MEDICATION_REQUEST_RESOURCE_TYPE,
                medicationRequest.getId()
        );
        return medicationRequestMapper.toFhirResponse(medicationRequest);
    }

    private MedicationRequestResponse loadExistingMedicationRequestForReplay(
            Long medicationRequestId,
            CustomUserDetails userDetails
    ) {
        MedicationRequestEntity medicationRequest = medicationRequestRepository.findById(medicationRequestId)
                .orElseThrow(() -> new ConflictException("Idempotency record references a missing MedicationRequest"));

        authorizationService.requireClinicalRecordReadAccess(
                userDetails,
                medicationRequest.getPatient().getId(),
                medicationRequest.getPractitioner().getId()
        );

        auditService.log(
                userDetails,
                AuditAction.MEDICATION_REQUEST_REPLAYED,
                MEDICATION_REQUEST_RESOURCE_TYPE,
                medicationRequest.getId()
        );
        return medicationRequestMapper.toFhirResponse(medicationRequest);
    }

    @Transactional(readOnly = true)
    public BundleResponse<MedicationRequestResponse> listMedicationRequestsByPatient(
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
        Page<MedicationRequestEntity> medicationRequests;

        if (userDetails.getRole() == Role.ADMIN) {
            medicationRequests = medicationRequestRepository.findByPatientId(patientId, pageable);
        } else if (userDetails.getRole() == Role.CLINICIAN) {
            authorizationService.requirePatientAccess(userDetails, patientId);
            Long practitionerId = authorizationService.requireCurrentPractitionerId(userDetails);
            medicationRequests = medicationRequestRepository.findByPatientIdAndPractitionerId(
                    patientId,
                    practitionerId,
                    pageable
            );
        } else {
            authorizationService.requirePatientAccess(userDetails, patientId);
            medicationRequests = medicationRequestRepository.findByPatientId(patientId, pageable);
        }

        return bundleMapper.toSearchset(medicationRequests.map(medicationRequestMapper::toFhirResponse));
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

    private String normalizeIdempotencyKey(String idempotencyKeyHeader) {
        if (idempotencyKeyHeader == null) {
            return null;
        }

        String idempotencyKey = idempotencyKeyHeader.trim();
        if (idempotencyKey.isBlank()) {
            throw new BadRequestException("Idempotency-Key must not be blank");
        }

        if (idempotencyKey.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new BadRequestException("Idempotency-Key must be at most 128 characters");
        }

        return idempotencyKey;
    }

    private void saveIdempotencyKey(
            String idempotencyKey,
            CustomUserDetails userDetails,
            Long medicationRequestId
    ) {
        try {
            idempotencyService.saveKey(
                    idempotencyKey,
                    userDetails.getUser(),
                    MEDICATION_REQUEST_RESOURCE_TYPE,
                    medicationRequestId
            );
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Idempotency key already exists for this MedicationRequest");
        }
    }

    private String trimOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private Pageable pageable(int page, int size) {
        return PageableUtil.of(
                page,
                size,
                Sort.by("authoredOn").descending().and(Sort.by("id").descending())
        );
    }
}
