package com.fhirbridge.service;

import com.fhirbridge.dto.CreateEncounterRequest;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.exception.BadRequestException;
import com.fhirbridge.exception.ConflictException;
import com.fhirbridge.exception.ResourceNotFoundException;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.EncounterResponse;
import com.fhirbridge.mapper.BundleMapper;
import com.fhirbridge.mapper.EncounterMapper;
import com.fhirbridge.repository.AppointmentRepository;
import com.fhirbridge.repository.EncounterRepository;
import com.fhirbridge.repository.PatientRepository;
import com.fhirbridge.repository.PractitionerRepository;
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
public class EncounterService {

    private final EncounterRepository encounterRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final PractitionerRepository practitionerRepository;
    private final AuthorizationService authorizationService;
    private final EncounterMapper encounterMapper;
    private final BundleMapper bundleMapper;
    private final AuditService auditService;

    public EncounterService(
            EncounterRepository encounterRepository,
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            PractitionerRepository practitionerRepository,
            AuthorizationService authorizationService,
            EncounterMapper encounterMapper,
            BundleMapper bundleMapper,
            AuditService auditService
    ) {
        this.encounterRepository = encounterRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.practitionerRepository = practitionerRepository;
        this.authorizationService = authorizationService;
        this.encounterMapper = encounterMapper;
        this.bundleMapper = bundleMapper;
        this.auditService = auditService;
    }

    @Transactional
    public EncounterResponse createEncounter(CreateEncounterRequest request, CustomUserDetails userDetails) {
        requireClinician(userDetails);

        AppointmentEntity appointment = appointmentRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new BadRequestException("Encounter can only be created from a BOOKED appointment");
        }

        String identifier = request.getIdentifier().trim();
        if (encounterRepository.existsByIdentifier(identifier)) {
            throw new ConflictException("Encounter identifier already exists");
        }

        if (encounterRepository.existsByAppointmentId(appointment.getId())) {
            throw new ConflictException("Encounter already exists for this appointment");
        }

        authorizeClinicianForEncounter(userDetails, appointment.getPatient().getId(), appointment.getPractitioner().getId());

        EncounterEntity encounter = new EncounterEntity();
        encounter.setIdentifier(identifier);
        encounter.setPatient(appointment.getPatient());
        encounter.setPractitioner(appointment.getPractitioner());
        encounter.setAppointment(appointment);
        encounter.setStatus(EncounterStatus.IN_PROGRESS);
        encounter.setStartTime(LocalDateTime.now());
        encounter.setEncounterType(request.getEncounterType().trim());

        try {
            EncounterEntity savedEncounter = encounterRepository.save(encounter);
            auditService.log(userDetails, AuditAction.ENCOUNTER_CREATED, "Encounter", savedEncounter.getId());
            return encounterMapper.toFhirResponse(savedEncounter);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Encounter conflicts with existing data");
        }
    }

    @Transactional
    public EncounterResponse getEncounterById(Long id, CustomUserDetails userDetails) {
        requireAuthenticatedUser(userDetails);

        EncounterEntity encounter = encounterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Encounter not found"));

        authorizeRead(userDetails, encounter);
        auditService.log(userDetails, AuditAction.ENCOUNTER_READ, "Encounter", encounter.getId());
        return encounterMapper.toFhirResponse(encounter);
    }

    @Transactional(readOnly = true)
    public BundleResponse<EncounterResponse> listEncountersByPatient(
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
        Page<EncounterEntity> encounters;

        if (userDetails.getRole() == Role.ADMIN) {
            encounters = encounterRepository.findByPatientId(patientId, pageable);
        } else if (userDetails.getRole() == Role.CLINICIAN) {
            authorizationService.requirePatientAccess(userDetails, patientId);
            PractitionerEntity practitioner = requireCurrentClinicianPractitioner(userDetails);
            encounters = encounterRepository.findByPatientIdAndPractitionerId(
                    patientId,
                    practitioner.getId(),
                    pageable
            );
        } else {
            authorizationService.requirePatientAccess(userDetails, patientId);
            encounters = encounterRepository.findByPatientId(patientId, pageable);
        }

        return bundleMapper.toSearchset(encounters.map(encounterMapper::toFhirResponse));
    }

    @Transactional
    public EncounterResponse finishEncounter(Long id, CustomUserDetails userDetails) {
        requireClinician(userDetails);

        EncounterEntity encounter = encounterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Encounter not found"));

        authorizeClinicianForEncounter(
                userDetails,
                encounter.getPatient().getId(),
                encounter.getPractitioner().getId()
        );

        if (encounter.getStatus() != EncounterStatus.IN_PROGRESS) {
            throw new BadRequestException("Only an IN_PROGRESS encounter can be finished");
        }

        LocalDateTime finishedAt = LocalDateTime.now();
        encounter.setStatus(EncounterStatus.FINISHED);
        encounter.setEndTime(finishedAt);
        encounter.getAppointment().setStatus(AppointmentStatus.FULFILLED);

        auditService.log(userDetails, AuditAction.ENCOUNTER_FINISHED, "Encounter", encounter.getId());
        return encounterMapper.toFhirResponse(encounter);
    }

    private void authorizeRead(CustomUserDetails userDetails, EncounterEntity encounter) {
        if (userDetails.getRole() == Role.ADMIN) {
            return;
        }

        authorizationService.requirePatientAccess(userDetails, encounter.getPatient().getId());

        if (userDetails.getRole() == Role.CLINICIAN) {
            requireOwnPractitioner(userDetails, encounter.getPractitioner().getId());
        }
    }

    private void authorizeClinicianForEncounter(
            CustomUserDetails userDetails,
            Long patientId,
            Long practitionerId
    ) {
        authorizationService.requirePatientAccess(userDetails, patientId);
        requireOwnPractitioner(userDetails, practitionerId);
    }

    private PractitionerEntity requireCurrentClinicianPractitioner(CustomUserDetails userDetails) {
        return practitionerRepository.findByUserId(userDetails.getId())
                .orElseThrow(() -> new AccessDeniedException("Access denied"));
    }

    private PractitionerEntity requireOwnPractitioner(CustomUserDetails userDetails, Long requestedPractitionerId) {
        PractitionerEntity currentPractitioner = requireCurrentClinicianPractitioner(userDetails);

        if (!currentPractitioner.getId().equals(requestedPractitionerId)) {
            throw new AccessDeniedException("Access denied");
        }

        return currentPractitioner;
    }

    private void requireClinician(CustomUserDetails userDetails) {
        requireAuthenticatedUser(userDetails);
        if (userDetails.getRole() != Role.CLINICIAN) {
            throw new AccessDeniedException("Access denied");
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
                Sort.by("startTime").descending().and(Sort.by("id").descending())
        );
    }
}
