package com.fhirbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.dto.AuditLogResponse;
import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.AuditLogEntity;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientAccess;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.entity.User;
import com.fhirbridge.repository.AppointmentRepository;
import com.fhirbridge.repository.AuditLogRepository;
import com.fhirbridge.repository.ConditionRepository;
import com.fhirbridge.repository.EncounterRepository;
import com.fhirbridge.repository.IdempotencyKeyRepository;
import com.fhirbridge.repository.MedicationRequestRepository;
import com.fhirbridge.repository.ObservationRepository;
import com.fhirbridge.repository.PatientAccessRepository;
import com.fhirbridge.repository.PatientRepository;
import com.fhirbridge.repository.PractitionerRepository;
import com.fhirbridge.repository.UserRepository;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.security.JwtService;
import com.fhirbridge.service.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditLoggingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PractitionerRepository practitionerRepository;

    @Autowired
    private PatientAccessRepository patientAccessRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private EncounterRepository encounterRepository;

    @Autowired
    private ObservationRepository observationRepository;

    @Autowired
    private ConditionRepository conditionRepository;

    @Autowired
    private MedicationRequestRepository medicationRequestRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private AuditService auditService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void cleanDatabase() {
        auditLogRepository.deleteAll();
        idempotencyKeyRepository.deleteAll();
        medicationRequestRepository.deleteAll();
        conditionRepository.deleteAll();
        observationRepository.deleteAll();
        encounterRepository.deleteAll();
        appointmentRepository.deleteAll();
        patientAccessRepository.deleteAll();
        patientRepository.deleteAll();
        practitionerRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void successfulResourceActionsCreateMetadataOnlyAuditLogs() throws Exception {
        User admin = saveUser("admin-audit@fhirbridge.demo", Role.ADMIN);

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("clinician-audit@fhirbridge.demo", Role.CLINICIAN)))
                .andExpect(status().isCreated());
        User clinician = userRepository.findByEmailIgnoreCase("clinician-audit@fhirbridge.demo").orElseThrow();

        Long patientId = responseId(mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientJson("AUD-P10010")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());
        PatientEntity patient = patientRepository.findById(patientId).orElseThrow();

        Long practitionerId = responseId(mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(clinician.getId(), "AUD-PR10010")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());
        PractitionerEntity practitioner = practitionerRepository.findById(practitionerId).orElseThrow();

        patientAccessRepository.save(new PatientAccess(clinician, patient));

        mockMvc.perform(get("/fhir/Patient/{id}", patientId)
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/Practitioner/{id}", practitionerId)
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk());

        LocalDateTime start = LocalDateTime.now()
                .plusDays(3)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);
        Long appointmentId = responseId(mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patientId, practitionerId, start)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());

        mockMvc.perform(get("/fhir/Appointment/{id}", appointmentId)
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk());

        Long encounterId = responseId(mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("AUD-ENC-10010", appointmentId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());

        mockMvc.perform(get("/fhir/Encounter/{id}", encounterId)
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk());

        Long observationId = responseId(mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(encounterId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());

        mockMvc.perform(get("/fhir/Observation/{id}", observationId)
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk());

        Long conditionId = responseId(mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conditionJson(encounterId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());

        mockMvc.perform(get("/fhir/Condition/{id}", conditionId)
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk());

        Long medicationRequestId = responseId(mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(encounterId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());

        mockMvc.perform(get("/fhir/MedicationRequest/{id}", medicationRequestId)
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk());

        mockMvc.perform(put("/fhir/Encounter/{id}/finish", encounterId)
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk());

        List<AuditAction> actions = auditLogRepository.findAll()
                .stream()
                .map(AuditLogEntity::getAction)
                .toList();

        assertThat(actions).contains(
                AuditAction.USER_CREATED,
                AuditAction.PATIENT_CREATED,
                AuditAction.PATIENT_READ,
                AuditAction.PRACTITIONER_CREATED,
                AuditAction.PRACTITIONER_READ,
                AuditAction.APPOINTMENT_CREATED,
                AuditAction.APPOINTMENT_READ,
                AuditAction.ENCOUNTER_CREATED,
                AuditAction.ENCOUNTER_READ,
                AuditAction.ENCOUNTER_FINISHED,
                AuditAction.OBSERVATION_CREATED,
                AuditAction.OBSERVATION_READ,
                AuditAction.CONDITION_CREATED,
                AuditAction.CONDITION_READ,
                AuditAction.MEDICATION_REQUEST_CREATED,
                AuditAction.MEDICATION_REQUEST_READ
        );

        AuditLogEntity medicationAudit = auditLogRepository.findAll()
                .stream()
                .filter(auditLog -> auditLog.getAction() == AuditAction.MEDICATION_REQUEST_CREATED)
                .findFirst()
                .orElseThrow();
        assertThat(medicationAudit.getActorEmail()).isEqualTo(clinician.getEmail());
        assertThat(medicationAudit.getActorRole()).isEqualTo(Role.CLINICIAN.name());
        assertThat(medicationAudit.getResourceType()).isEqualTo("MedicationRequest");
        assertThat(medicationAudit.getResourceId()).isEqualTo(medicationRequestId);
        assertThat(medicationAudit.getUser().getId()).isEqualTo(clinician.getId());
    }

    @Test
    void failedOrForbiddenActionsDoNotCreateSuccessfulAuditRows() throws Exception {
        User clinician = saveUser("clinician-denied-audit@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("AUD-DENIED-PATIENT");
        PractitionerEntity practitioner = savePractitioner(clinician, "AUD-DENIED-PR");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, 2, AppointmentStatus.BOOKED);
        EncounterEntity finishedEncounter = saveEncounter(
                patient,
                practitioner,
                appointment,
                EncounterStatus.FINISHED
        );
        patientAccessRepository.save(new PatientAccess(clinician, patient));

        User noAccessClient = saveUser("client-denied-audit@fhirbridge.demo", Role.INTEGRATION_CLIENT);

        mockMvc.perform(get("/fhir/Patient/{id}", patient.getId())
                        .header("Authorization", bearerToken(noAccessClient)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(finishedEncounter.getId())))
                .andExpect(status().isBadRequest());

        List<AuditAction> actions = auditLogRepository.findAll()
                .stream()
                .map(AuditLogEntity::getAction)
                .toList();

        assertThat(actions).doesNotContain(AuditAction.PATIENT_READ, AuditAction.OBSERVATION_CREATED);
        assertThat(auditLogRepository.count()).isZero();
    }

    @Test
    void adminAuditEndpointSupportsSecurityPaginationOrderingAndFilters() throws Exception {
        User admin = saveUser("admin-audit-list@fhirbridge.demo", Role.ADMIN);
        User clinician = saveUser("clinician-audit-list@fhirbridge.demo", Role.CLINICIAN);

        auditService.log(new CustomUserDetails(admin), AuditAction.USER_CREATED, "User", clinician.getId());
        auditService.log(new CustomUserDetails(clinician), AuditAction.PATIENT_READ, "Patient", 10L);
        auditService.log(new CustomUserDetails(clinician), AuditAction.OBSERVATION_CREATED, "Observation", 20L);

        mockMvc.perform(get("/api/admin/audit-logs")
                        .param("page", "0")
                        .param("size", "2")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].action").value("OBSERVATION_CREATED"));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .param("action", "PATIENT_READ")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.content[0].resourceType").value("Patient"));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .param("resourceType", "Observation")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.content[0].action").value("OBSERVATION_CREATED"));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/audit-logs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void idempotencyReplayAuditsReplayWithoutSecondCreatedAudit() throws Exception {
        User clinician = saveUser("clinician-replay-audit@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("AUD-REPLAY-PATIENT");
        PractitionerEntity practitioner = savePractitioner(clinician, "AUD-REPLAY-PR");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, 4, AppointmentStatus.BOOKED);
        EncounterEntity encounter = saveEncounter(patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(clinician, patient));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(clinician))
                        .header("Idempotency-Key", "audit-replay-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(encounter.getId())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(clinician))
                        .header("Idempotency-Key", "audit-replay-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(encounter.getId())))
                .andExpect(status().isOk());

        List<AuditAction> medicationActions = auditLogRepository.findAll()
                .stream()
                .map(AuditLogEntity::getAction)
                .filter(action -> action == AuditAction.MEDICATION_REQUEST_CREATED
                        || action == AuditAction.MEDICATION_REQUEST_REPLAYED)
                .toList();

        assertThat(medicationActions).containsExactlyInAnyOrder(
                AuditAction.MEDICATION_REQUEST_CREATED,
                AuditAction.MEDICATION_REQUEST_REPLAYED
        );
    }

    @Test
    void auditEntityAndResponseExposeOnlyMetadataFields() {
        Set<String> auditEntityFields = fieldNames(AuditLogEntity.class);
        Set<String> auditResponseFields = fieldNames(AuditLogResponse.class);

        assertThat(auditEntityFields).contains(
                "id",
                "user",
                "actorEmail",
                "actorRole",
                "action",
                "resourceType",
                "resourceId",
                "createdAt"
        );
        assertThat(auditResponseFields).contains(
                "id",
                "userId",
                "actorEmail",
                "actorRole",
                "action",
                "resourceType",
                "resourceId",
                "createdAt"
        );
        assertThat(auditEntityFields).doesNotContain(
                "medication",
                "dosage",
                "instructions",
                "observationValue",
                "patientName",
                "requestBody",
                "responseBody",
                "authorizationHeader",
                "jwt"
        );
        assertThat(auditResponseFields).doesNotContain(
                "medication",
                "dosage",
                "instructions",
                "observationValue",
                "patientName",
                "requestBody",
                "responseBody",
                "authorizationHeader",
                "jwt"
        );
    }

    private Long responseId(String responseBody) throws Exception {
        JsonNode response = objectMapper.readTree(responseBody);
        return response.get("id").asLong();
    }

    private Set<String> fieldNames(Class<?> type) {
        return List.of(type.getDeclaredFields())
                .stream()
                .map(Field::getName)
                .collect(Collectors.toSet());
    }

    private User saveUser(String email, Role role) {
        User user = new User(
                email.trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode("StrongPass123"),
                role
        );
        return userRepository.save(user);
    }

    private PatientEntity savePatient(String identifier) {
        PatientEntity patient = new PatientEntity();
        patient.setIdentifier(identifier);
        patient.setFirstName("Aarav");
        patient.setLastName("Sharma");
        patient.setGender(Gender.MALE);
        patient.setBirthDate(LocalDate.of(2002, 5, 14));
        patient.setPhone("9000000000");
        patient.setEmail(identifier.toLowerCase(Locale.ROOT) + "@example.com");
        patient.setAddress("Hyderabad");
        return patientRepository.save(patient);
    }

    private PractitionerEntity savePractitioner(User user, String identifier) {
        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setUser(user);
        practitioner.setIdentifier(identifier);
        practitioner.setFirstName("Ananya");
        practitioner.setLastName("Rao");
        practitioner.setSpecialization("Dermatology");
        practitioner.setLicenseNumber("LIC-2026-" + identifier);
        practitioner.setPhone("9000000001");
        practitioner.setEmail(identifier.toLowerCase(Locale.ROOT) + "@example.com");
        practitioner.setActive(true);
        return practitionerRepository.save(practitioner);
    }

    private AppointmentEntity saveAppointment(
            PatientEntity patient,
            PractitionerEntity practitioner,
            int dayOffset,
            AppointmentStatus status
    ) {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(LocalDateTime.now()
                .plusDays(dayOffset)
                .withHour(11)
                .withMinute(0)
                .withSecond(0)
                .withNano(0));
        appointment.setEndTime(appointment.getStartTime().plusMinutes(30));
        appointment.setStatus(status);
        appointment.setReason("Consultation");
        return appointmentRepository.save(appointment);
    }

    private EncounterEntity saveEncounter(
            PatientEntity patient,
            PractitionerEntity practitioner,
            AppointmentEntity appointment,
            EncounterStatus status
    ) {
        EncounterEntity encounter = new EncounterEntity();
        encounter.setIdentifier("AUD-ENC-" + appointment.getId());
        encounter.setPatient(patient);
        encounter.setPractitioner(practitioner);
        encounter.setAppointment(appointment);
        encounter.setStatus(status);
        encounter.setStartTime(LocalDateTime.now().minusMinutes(10));
        encounter.setEncounterType("OUTPATIENT");
        if (status == EncounterStatus.FINISHED || status == EncounterStatus.CANCELLED) {
            encounter.setEndTime(LocalDateTime.now());
        }
        return encounterRepository.save(encounter);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }

    private String createUserJson(String email, Role role) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("email", email);
        request.put("password", "StrongPass123");
        request.put("role", role.name());
        return objectMapper.writeValueAsString(request);
    }

    private String patientJson(String identifier) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("identifier", identifier);
        request.put("firstName", "Aarav");
        request.put("lastName", "Sharma");
        request.put("gender", "MALE");
        request.put("birthDate", "2002-05-14");
        request.put("phone", "9000000000");
        request.put("email", identifier.toLowerCase(Locale.ROOT) + "@example.com");
        request.put("address", "Hyderabad");
        return objectMapper.writeValueAsString(request);
    }

    private String practitionerJson(Long userId, String identifier) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("userId", userId);
        request.put("identifier", identifier);
        request.put("firstName", "Ananya");
        request.put("lastName", "Rao");
        request.put("specialization", "Dermatology");
        request.put("licenseNumber", "LIC-2026-" + identifier);
        request.put("phone", "9000000001");
        request.put("email", identifier.toLowerCase(Locale.ROOT) + "@example.com");
        return objectMapper.writeValueAsString(request);
    }

    private String appointmentJson(Long patientId, Long practitionerId, LocalDateTime start) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("patientId", patientId);
        request.put("practitionerId", practitionerId);
        request.put("start", start);
        request.put("end", start.plusMinutes(30));
        request.put("reason", "Consultation");
        return objectMapper.writeValueAsString(request);
    }

    private String encounterJson(String identifier, Long appointmentId) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("identifier", identifier);
        request.put("appointmentId", appointmentId);
        request.put("encounterType", "OUTPATIENT");
        return objectMapper.writeValueAsString(request);
    }

    private String observationJson(Long encounterId) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("encounterId", encounterId);
        request.put("code", "body-temperature");
        request.put("display", "Body Temperature");
        request.put("value", new BigDecimal("37.2"));
        request.put("unit", "C");
        request.put("status", "FINAL");
        return objectMapper.writeValueAsString(request);
    }

    private String conditionJson(Long encounterId) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("encounterId", encounterId);
        request.put("code", "J06.9");
        request.put("display", "Acute upper respiratory infection");
        request.put("clinicalStatus", "ACTIVE");
        request.put("verificationStatus", "CONFIRMED");
        return objectMapper.writeValueAsString(request);
    }

    private String medicationRequestJson(Long encounterId) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("encounterId", encounterId);
        request.put("medication", "Cetirizine");
        request.put("dosage", "10 mg");
        request.put("frequency", "Once daily");
        request.put("duration", "5 days");
        request.put("instructions", "Take after food");
        return objectMapper.writeValueAsString(request);
    }
}
