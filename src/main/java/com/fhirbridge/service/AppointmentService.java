package com.fhirbridge.service;

import com.fhirbridge.dto.CreateAppointmentRequest;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.exception.BadRequestException;
import com.fhirbridge.exception.ConflictException;
import com.fhirbridge.exception.ResourceNotFoundException;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.AppointmentResponse;
import com.fhirbridge.mapper.AppointmentMapper;
import com.fhirbridge.mapper.BundleMapper;
import com.fhirbridge.repository.AppointmentRepository;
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
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class AppointmentService {

    private static final List<AppointmentStatus> BLOCKING_STATUSES = List.of(
            AppointmentStatus.PROPOSED,
            AppointmentStatus.BOOKED
    );

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final PractitionerRepository practitionerRepository;
    private final AuthorizationService authorizationService;
    private final AppointmentMapper appointmentMapper;
    private final BundleMapper bundleMapper;
    private final AuditService auditService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            PractitionerRepository practitionerRepository,
            AuthorizationService authorizationService,
            AppointmentMapper appointmentMapper,
            BundleMapper bundleMapper,
            AuditService auditService
    ) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.practitionerRepository = practitionerRepository;
        this.authorizationService = authorizationService;
        this.appointmentMapper = appointmentMapper;
        this.bundleMapper = bundleMapper;
        this.auditService = auditService;
    }

    @Transactional
    public AppointmentResponse createAppointment(CreateAppointmentRequest request, CustomUserDetails userDetails) {
        requireAuthenticatedUser(userDetails);
        validateTimeRange(request);

        PatientEntity patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        PractitionerEntity practitioner = practitionerRepository.findById(request.getPractitionerId())
                .orElseThrow(() -> new ResourceNotFoundException("Practitioner not found"));

        if (!practitioner.isActive()) {
            throw new BadRequestException("Practitioner is inactive");
        }

        authorizeCreate(userDetails, patient.getId(), practitioner.getId());
        validateAvailableSlot(practitioner.getId(), request);

        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(request.getStart());
        appointment.setEndTime(request.getEnd());
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointment.setReason(trimToNull(request.getReason()));

        try {
            AppointmentEntity savedAppointment = appointmentRepository.save(appointment);
            auditService.log(userDetails, AuditAction.APPOINTMENT_CREATED, "Appointment", savedAppointment.getId());
            return appointmentMapper.toFhirResponse(savedAppointment);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Appointment slot is already booked");
        }
    }

    @Transactional
    public AppointmentResponse getAppointmentById(Long id, CustomUserDetails userDetails) {
        requireAuthenticatedUser(userDetails);
        AppointmentEntity appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        authorizeRead(userDetails, appointment);
        auditService.log(userDetails, AuditAction.APPOINTMENT_READ, "Appointment", appointment.getId());
        return appointmentMapper.toFhirResponse(appointment);
    }

    @Transactional(readOnly = true)
    public BundleResponse<AppointmentResponse> searchAppointments(
            Long patientId,
            Long practitionerId,
            int page,
            int size,
            CustomUserDetails userDetails
    ) {
        requireAuthenticatedUser(userDetails);

        if (patientId == null && practitionerId == null) {
            throw new BadRequestException("patient or practitioner query parameter is required");
        }

        Pageable pageable = pageable(page, size);
        Page<AppointmentEntity> appointments;

        if (patientId != null && practitionerId != null) {
            patientRepository.findById(patientId)
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
            practitionerRepository.findById(practitionerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Practitioner not found"));
            authorizationService.requirePatientAccess(userDetails, patientId);
            if (userDetails.getRole() == Role.CLINICIAN) {
                requireOwnPractitioner(userDetails, practitionerId);
            }
            appointments = appointmentRepository.findByPatientIdAndPractitionerId(patientId, practitionerId, pageable);
        } else if (patientId != null) {
            patientRepository.findById(patientId)
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
            if (userDetails.getRole() == Role.ADMIN) {
                appointments = appointmentRepository.findByPatientId(patientId, pageable);
            } else if (userDetails.getRole() == Role.CLINICIAN) {
                authorizationService.requirePatientAccess(userDetails, patientId);
                Long currentPractitionerId = authorizationService.requireCurrentPractitionerId(userDetails);
                appointments = appointmentRepository.findByPatientIdAndPractitionerId(
                        patientId,
                        currentPractitionerId,
                        pageable
                );
            } else {
                authorizationService.requirePatientAccess(userDetails, patientId);
                appointments = appointmentRepository.findByPatientId(patientId, pageable);
            }
        } else {
            appointments = listByPractitioner(practitionerId, pageable, userDetails);
        }

        return bundleMapper.toSearchset(appointments.map(appointmentMapper::toFhirResponse));
    }

    private Page<AppointmentEntity> listByPractitioner(
            Long practitionerId,
            Pageable pageable,
            CustomUserDetails userDetails
    ) {
        practitionerRepository.findById(practitionerId)
                .orElseThrow(() -> new ResourceNotFoundException("Practitioner not found"));

        if (userDetails.getRole() == Role.INTEGRATION_CLIENT) {
            throw new AccessDeniedException("Access denied");
        }

        if (userDetails.getRole() == Role.CLINICIAN) {
            requireOwnPractitioner(userDetails, practitionerId);
        }

        return appointmentRepository.findByPractitionerId(practitionerId, pageable);
    }

    private void validateTimeRange(CreateAppointmentRequest request) {
        if (!request.getStart().isBefore(request.getEnd())) {
            throw new BadRequestException("Appointment start must be before end");
        }
    }

    private void requireAuthenticatedUser(CustomUserDetails userDetails) {
        if (userDetails == null) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void validateAvailableSlot(Long practitionerId, CreateAppointmentRequest request) {
        if (appointmentRepository.existsOverlappingAppointment(
                practitionerId,
                request.getStart(),
                request.getEnd(),
                BLOCKING_STATUSES
        )) {
            throw new ConflictException("Appointment overlaps with an existing booking");
        }

        if (appointmentRepository.existsByPractitionerIdAndStartTimeAndStatus(
                practitionerId,
                request.getStart(),
                AppointmentStatus.BOOKED
        )) {
            throw new ConflictException("Appointment slot is already booked");
        }
    }

    private void authorizeCreate(CustomUserDetails userDetails, Long patientId, Long practitionerId) {
        if (userDetails.getRole() == Role.ADMIN) {
            return;
        }

        if (userDetails.getRole() != Role.CLINICIAN) {
            throw new AccessDeniedException("Access denied");
        }

        authorizationService.requirePatientAccess(userDetails, patientId);

        requireOwnPractitioner(userDetails, practitionerId);
    }

    private void authorizeRead(CustomUserDetails userDetails, AppointmentEntity appointment) {
        if (userDetails.getRole() == Role.ADMIN) {
            return;
        }

        authorizationService.requirePatientAccess(userDetails, appointment.getPatient().getId());

        if (userDetails.getRole() == Role.CLINICIAN) {
            requireOwnPractitioner(userDetails, appointment.getPractitioner().getId());
        }
    }

    private PractitionerEntity requireOwnPractitioner(CustomUserDetails userDetails, Long requestedPractitionerId) {
        PractitionerEntity currentPractitioner = practitionerRepository.findByUserId(userDetails.getId())
                .orElseThrow(() -> new AccessDeniedException("Access denied"));

        if (!currentPractitioner.getId().equals(requestedPractitionerId)) {
            throw new AccessDeniedException("Access denied");
        }

        return currentPractitioner;
    }

    private Pageable pageable(int page, int size) {
        return PageableUtil.of(
                page,
                size,
                Sort.by("startTime").ascending().and(Sort.by("id").ascending())
        );
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
