package com.fhirbridge.service;

import com.fhirbridge.dto.CreatePatientRequest;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.exception.BadRequestException;
import com.fhirbridge.exception.ConflictException;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.PatientResponse;
import com.fhirbridge.mapper.BundleMapper;
import com.fhirbridge.mapper.PatientMapper;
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
import org.springframework.util.StringUtils;

import java.time.LocalDate;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;
    private final BundleMapper bundleMapper;
    private final AuthorizationService authorizationService;
    private final PatientCacheService patientCacheService;
    private final AuditService auditService;

    public PatientService(
            PatientRepository patientRepository,
            PatientMapper patientMapper,
            BundleMapper bundleMapper,
            AuthorizationService authorizationService,
            PatientCacheService patientCacheService,
            AuditService auditService
    ) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
        this.bundleMapper = bundleMapper;
        this.authorizationService = authorizationService;
        this.patientCacheService = patientCacheService;
        this.auditService = auditService;
    }

    @Transactional
    public PatientResponse createPatient(CreatePatientRequest request, CustomUserDetails userDetails) {
        String identifier = request.getIdentifier().trim();

        if (patientRepository.existsByIdentifier(identifier)) {
            throw new ConflictException("Patient identifier already exists");
        }

        PatientEntity patient = patientMapper.toEntity(request);

        try {
            PatientEntity savedPatient = patientRepository.save(patient);
            auditService.log(userDetails, AuditAction.PATIENT_CREATED, "Patient", savedPatient.getId());
            return patientMapper.toFhirResponse(savedPatient);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Patient identifier already exists");
        }
    }

    @Transactional
    public PatientResponse getPatientById(Long id, CustomUserDetails userDetails) {
        PatientResponse patient = patientCacheService.getPatientById(id);

        authorizationService.requirePatientAccess(userDetails, id);
        auditService.log(userDetails, AuditAction.PATIENT_READ, "Patient", id);

        return patient;
    }

    @Transactional(readOnly = true)
    public BundleResponse<PatientResponse> searchPatients(
            String name,
            String identifier,
            LocalDate birthDate,
            int page,
            int size,
            CustomUserDetails userDetails
    ) {
        requireAuthenticatedUser(userDetails);
        validateSingleSearchParameter(name, identifier, birthDate);

        Pageable pageable = PageableUtil.of(page, size, Sort.by("id").ascending());
        Page<PatientEntity> patients = findPatients(name, identifier, birthDate, pageable, userDetails);

        return bundleMapper.toSearchset(patients.map(patientMapper::toFhirResponse));
    }

    private Page<PatientEntity> findPatients(
            String name,
            String identifier,
            LocalDate birthDate,
            Pageable pageable,
            CustomUserDetails userDetails
    ) {
        if (userDetails.getRole() == Role.ADMIN) {
            return findPatientsForAdmin(name, identifier, birthDate, pageable);
        }

        Long userId = userDetails.getId();
        if (StringUtils.hasText(identifier)) {
            return patientRepository.findAuthorizedByIdentifier(userId, identifier.trim(), pageable);
        }
        if (birthDate != null) {
            return patientRepository.findAuthorizedByBirthDate(userId, birthDate, pageable);
        }
        if (StringUtils.hasText(name)) {
            return patientRepository.findAuthorizedByName(userId, name.trim(), pageable);
        }
        return patientRepository.findAuthorizedPatients(userId, pageable);
    }

    private Page<PatientEntity> findPatientsForAdmin(
            String name,
            String identifier,
            LocalDate birthDate,
            Pageable pageable
    ) {
        if (StringUtils.hasText(identifier)) {
            return patientRepository.findByIdentifier(identifier.trim(), pageable);
        }
        if (birthDate != null) {
            return patientRepository.findByBirthDate(birthDate, pageable);
        }
        if (StringUtils.hasText(name)) {
            String trimmedName = name.trim();
            return patientRepository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                    trimmedName,
                    trimmedName,
                    pageable
            );
        }
        return patientRepository.findAll(pageable);
    }

    private void validateSingleSearchParameter(String name, String identifier, LocalDate birthDate) {
        int providedParameters = 0;
        if (StringUtils.hasText(name)) {
            providedParameters++;
        }
        if (StringUtils.hasText(identifier)) {
            providedParameters++;
        }
        if (birthDate != null) {
            providedParameters++;
        }

        if (providedParameters > 1) {
            throw new BadRequestException("Use only one patient search parameter at a time");
        }
    }

    private void requireAuthenticatedUser(CustomUserDetails userDetails) {
        if (userDetails == null) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
