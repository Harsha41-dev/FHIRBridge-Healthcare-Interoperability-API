package com.fhirbridge.service;

import com.fhirbridge.dto.CreatePractitionerRequest;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.entity.User;
import com.fhirbridge.exception.BadRequestException;
import com.fhirbridge.exception.ConflictException;
import com.fhirbridge.exception.ResourceNotFoundException;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.PractitionerResponse;
import com.fhirbridge.mapper.BundleMapper;
import com.fhirbridge.mapper.PractitionerMapper;
import com.fhirbridge.repository.PractitionerRepository;
import com.fhirbridge.repository.UserRepository;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.util.PageableUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class PractitionerService {

    private final PractitionerRepository practitionerRepository;
    private final UserRepository userRepository;
    private final PractitionerMapper practitionerMapper;
    private final BundleMapper bundleMapper;
    private final PractitionerCacheService practitionerCacheService;
    private final AuditService auditService;

    public PractitionerService(
            PractitionerRepository practitionerRepository,
            UserRepository userRepository,
            PractitionerMapper practitionerMapper,
            BundleMapper bundleMapper,
            PractitionerCacheService practitionerCacheService,
            AuditService auditService
    ) {
        this.practitionerRepository = practitionerRepository;
        this.userRepository = userRepository;
        this.practitionerMapper = practitionerMapper;
        this.bundleMapper = bundleMapper;
        this.practitionerCacheService = practitionerCacheService;
        this.auditService = auditService;
    }

    @Transactional
    public PractitionerResponse createPractitioner(CreatePractitionerRequest request, CustomUserDetails userDetails) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        validateLinkedUser(user);
        validateUniquePractitioner(request);

        PractitionerEntity practitioner = practitionerMapper.toEntity(request, user);

        try {
            PractitionerEntity savedPractitioner = practitionerRepository.save(practitioner);
            auditService.log(userDetails, AuditAction.PRACTITIONER_CREATED, "Practitioner", savedPractitioner.getId());
            return practitionerMapper.toFhirResponse(savedPractitioner);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Practitioner conflicts with existing data");
        }
    }

    @Transactional
    public PractitionerResponse getPractitionerById(Long id, CustomUserDetails userDetails) {
        PractitionerResponse practitioner = practitionerCacheService.getPractitionerById(id);

        if (!practitioner.isActive() && (userDetails == null || userDetails.getRole() != Role.ADMIN)) {
            throw new ResourceNotFoundException("Practitioner not found");
        }

        auditService.log(userDetails, AuditAction.PRACTITIONER_READ, "Practitioner", id);
        return practitioner;
    }

    @Transactional(readOnly = true)
    public BundleResponse<PractitionerResponse> searchPractitioners(String specialization, int page, int size) {
        Pageable pageable = PageableUtil.of(
                page,
                size,
                Sort.by("lastName").ascending().and(Sort.by("firstName").ascending())
        );

        Page<PractitionerEntity> practitioners = StringUtils.hasText(specialization)
                ? practitionerRepository.findByActiveTrueAndSpecializationContainingIgnoreCase(
                        specialization.trim(),
                        pageable
                )
                : practitionerRepository.findByActiveTrue(pageable);

        return bundleMapper.toSearchset(practitioners.map(practitionerMapper::toFhirResponse));
    }

    private void validateLinkedUser(User user) {
        if (user.getRole() != Role.CLINICIAN) {
            throw new BadRequestException("Practitioner can only be linked to a CLINICIAN user");
        }

        if (!user.isEnabled()) {
            throw new BadRequestException("Practitioner user must be enabled");
        }

        if (practitionerRepository.existsByUserId(user.getId())) {
            throw new ConflictException("User already has a practitioner profile");
        }
    }

    private void validateUniquePractitioner(CreatePractitionerRequest request) {
        if (practitionerRepository.existsByIdentifier(request.getIdentifier().trim())) {
            throw new ConflictException("Practitioner identifier already exists");
        }

        if (practitionerRepository.existsByLicenseNumber(request.getLicenseNumber().trim())) {
            throw new ConflictException("Practitioner license number already exists");
        }
    }
}
