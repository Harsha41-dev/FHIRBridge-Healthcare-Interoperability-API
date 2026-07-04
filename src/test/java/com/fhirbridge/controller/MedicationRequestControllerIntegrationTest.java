package com.fhirbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.MedicationRequestEntity;
import com.fhirbridge.entity.MedicationRequestStatus;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MedicationRequestControllerIntegrationTest {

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
    private AuditLogRepository auditLogRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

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
    void owningClinicianCreatesMedicationRequestForInProgressEncounter() throws Exception {
        ClinicalFixture fixture = clinicalFixture("create", EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));

        String responseBody = mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("MedicationRequest"))
                .andExpect(jsonPath("$.status").value("active"))
                .andExpect(jsonPath("$.intent").value("order"))
                .andExpect(jsonPath("$.medicationCodeableConcept.text").value("Cetirizine"))
                .andExpect(jsonPath("$.subject.reference").value("Patient/" + fixture.patient().getId()))
                .andExpect(jsonPath("$.encounter.reference").value("Encounter/" + fixture.encounter().getId()))
                .andExpect(jsonPath("$.requester.reference").value("Practitioner/" + fixture.practitioner().getId()))
                .andExpect(jsonPath("$.authoredOn").exists())
                .andExpect(jsonPath("$.dosageInstruction[0].text")
                        .value("10 mg, Once daily, for 5 days. Take after food"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.get("id").isTextual()).isTrue();

        MedicationRequestEntity medicationRequest = medicationRequestRepository.findAll().get(0);
        assertThat(medicationRequest.getPatient().getId()).isEqualTo(fixture.patient().getId());
        assertThat(medicationRequest.getPractitioner().getId()).isEqualTo(fixture.practitioner().getId());
        assertThat(medicationRequest.getStatus()).isEqualTo(MedicationRequestStatus.ACTIVE);
        assertThat(medicationRequest.getAuthoredOn()).isNotNull();
        assertThat(medicationRequest.getMedication()).isEqualTo("Cetirizine");
        assertThat(medicationRequest.getInstructions()).isEqualTo("Take after food");
        assertThat(idempotencyKeyRepository.count()).isZero();
    }

    @Test
    void idempotencyKeyCreatesRecordAndReplayReturnsSameMedicationRequest() throws Exception {
        ClinicalFixture fixture = clinicalFixture("idempotent", EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));

        String firstResponseBody = mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .header("Idempotency-Key", "medreq-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("MedicationRequest"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String firstId = objectMapper.readTree(firstResponseBody).get("id").asText();
        assertThat(medicationRequestRepository.count()).isEqualTo(1);
        assertThat(idempotencyKeyRepository.count()).isEqualTo(1);

        String replayResponseBody = mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .header("Idempotency-Key", "medreq-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("MedicationRequest"))
                .andExpect(jsonPath("$.id").value(firstId))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String replayId = objectMapper.readTree(replayResponseBody).get("id").asText();
        assertThat(replayId).isEqualTo(firstId);
        assertThat(medicationRequestRepository.count()).isEqualTo(1);
        assertThat(idempotencyKeyRepository.count()).isEqualTo(1);

        assertThat(idempotencyKeyRepository.findAll().get(0).getIdempotencyKey()).isEqualTo("medreq-001");
        assertThat(idempotencyKeyRepository.findAll().get(0).getResourceType()).isEqualTo("MedicationRequest");
        assertThat(idempotencyKeyRepository.findAll().get(0).getResourceId()).isEqualTo(Long.valueOf(firstId));
    }

    @Test
    void sameTextualIdempotencyKeyForDifferentUsersIsIndependent() throws Exception {
        ClinicalFixture firstFixture = clinicalFixture("same-key-one", EncounterStatus.IN_PROGRESS);
        ClinicalFixture secondFixture = clinicalFixture("same-key-two", EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(firstFixture.clinician(), firstFixture.patient()));
        patientAccessRepository.save(new PatientAccess(secondFixture.clinician(), secondFixture.patient()));

        String firstResponseBody = mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(firstFixture.clinician()))
                        .header("Idempotency-Key", "shared-medreq-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(firstFixture.encounter().getId())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String secondResponseBody = mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(secondFixture.clinician()))
                        .header("Idempotency-Key", "shared-medreq-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(secondFixture.encounter().getId())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String firstId = objectMapper.readTree(firstResponseBody).get("id").asText();
        String secondId = objectMapper.readTree(secondResponseBody).get("id").asText();

        assertThat(secondId).isNotEqualTo(firstId);
        assertThat(medicationRequestRepository.count()).isEqualTo(2);
        assertThat(idempotencyKeyRepository.count()).isEqualTo(2);
    }

    @Test
    void idempotencyReplayStillRequiresAuthorization() throws Exception {
        ClinicalFixture fixture = clinicalFixture("replay-auth", EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .header("Idempotency-Key", "replay-auth-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isCreated());

        patientAccessRepository.deleteAll();

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .header("Idempotency-Key", "replay-auth-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("forbidden"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));

        assertThat(medicationRequestRepository.count()).isEqualTo(1);
        assertThat(idempotencyKeyRepository.count()).isEqualTo(1);
        assertThat(auditLogRepository.findAll())
                .extracting(auditLog -> auditLog.getAction())
                .containsExactly(AuditAction.MEDICATION_REQUEST_CREATED);
    }

    @Test
    void invalidIdempotencyKeyReturns400OperationOutcome() throws Exception {
        ClinicalFixture fixture = clinicalFixture("bad-key", EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .header("Idempotency-Key", "   ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("invalid"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Idempotency-Key must not be blank"));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .header("Idempotency-Key", "x".repeat(129))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("invalid"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Idempotency-Key must be at most 128 characters"));

        assertThat(medicationRequestRepository.count()).isZero();
        assertThat(idempotencyKeyRepository.count()).isZero();
    }

    @Test
    void wrongClinicianCannotCreateMedicationRequest() throws Exception {
        ClinicalFixture fixture = clinicalFixture("wrong-create", EncounterStatus.IN_PROGRESS);
        User wrongClinician = saveUser("clinician2-med-create@fhirbridge.demo", Role.CLINICIAN);
        savePractitioner(wrongClinician, "PR-MED-WRONG");
        patientAccessRepository.save(new PatientAccess(wrongClinician, fixture.patient()));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(wrongClinician))
                        .header("Idempotency-Key", "wrong-clinician-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));

        assertThat(medicationRequestRepository.count()).isZero();
        assertThat(idempotencyKeyRepository.count()).isZero();
    }

    @Test
    void clinicianWithoutPatientAccessCannotCreateMedicationRequest() throws Exception {
        ClinicalFixture fixture = clinicalFixture("no-access-create", EncounterStatus.IN_PROGRESS);

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void adminAndIntegrationClientCannotCreateMedicationRequest() throws Exception {
        ClinicalFixture fixture = clinicalFixture("role-create", EncounterStatus.IN_PROGRESS);
        User admin = saveUser("admin-med-create@fhirbridge.demo", Role.ADMIN);
        User integrationClient = saveUser("client-med-create@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        patientAccessRepository.save(new PatientAccess(integrationClient, fixture.patient()));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(integrationClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void medicationRequestCreateRequiresExistingInProgressEncounter() throws Exception {
        ClinicalFixture finishedFixture = clinicalFixture("finished", EncounterStatus.FINISHED);
        ClinicalFixture cancelledFixture = clinicalFixture("cancelled", EncounterStatus.CANCELLED);
        patientAccessRepository.save(new PatientAccess(finishedFixture.clinician(), finishedFixture.patient()));
        patientAccessRepository.save(new PatientAccess(cancelledFixture.clinician(), cancelledFixture.patient()));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(finishedFixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(finishedFixture.encounter().getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Clinical records can only be added to an IN_PROGRESS encounter"));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(cancelledFixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(cancelledFixture.encounter().getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Clinical records can only be added to an IN_PROGRESS encounter"));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(finishedFixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicationRequestJson(999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Encounter not found"));
    }

    @Test
    void medicationRequestCreateValidatesRequiredFields() throws Exception {
        ClinicalFixture fixture = clinicalFixture("validation", EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidMedicationRequestJson(fixture.encounter().getId(), "medication")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidMedicationRequestJson(fixture.encounter().getId(), "dosage")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidMedicationRequestJson(fixture.encounter().getId(), "frequency")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidMedicationRequestJson(fixture.encounter().getId(), "duration")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void medicationRequestRetrievalRespectsAuthorization() throws Exception {
        ClinicalFixture fixture = clinicalFixture("read", EncounterStatus.IN_PROGRESS);
        User admin = saveUser("admin-med-read@fhirbridge.demo", Role.ADMIN);
        User integrationClient = saveUser("client-med-read@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User noAccessClient = saveUser("client-med-no-access@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User wrongClinician = saveUser("clinician2-med-read@fhirbridge.demo", Role.CLINICIAN);
        savePractitioner(wrongClinician, "PR-MED-READ-WRONG");
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));
        patientAccessRepository.save(new PatientAccess(integrationClient, fixture.patient()));
        patientAccessRepository.save(new PatientAccess(wrongClinician, fixture.patient()));
        MedicationRequestEntity medicationRequest = saveMedicationRequest(fixture, "Cetirizine");

        mockMvc.perform(get("/fhir/MedicationRequest/{id}", medicationRequest.getId())
                        .header("Authorization", bearerToken(fixture.clinician())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(String.valueOf(medicationRequest.getId())))
                .andExpect(jsonPath("$.status").value("active"));

        mockMvc.perform(get("/fhir/MedicationRequest/{id}", medicationRequest.getId())
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/MedicationRequest/{id}", medicationRequest.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/MedicationRequest/{id}", medicationRequest.getId())
                        .header("Authorization", bearerToken(wrongClinician)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/fhir/MedicationRequest/{id}", medicationRequest.getId())
                        .header("Authorization", bearerToken(noAccessClient)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/fhir/MedicationRequest/{id}", 999L)
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("MedicationRequest not found"));
    }

    @Test
    void patientListingRespectsAccessAndClinicianOwnership() throws Exception {
        ClinicalFixture ownerFixture = clinicalFixture("list-owner", EncounterStatus.IN_PROGRESS);
        User secondClinician = saveUser("clinician2-med-list@fhirbridge.demo", Role.CLINICIAN);
        PractitionerEntity secondPractitioner = savePractitioner(secondClinician, "PR-MED-LIST-SECOND");
        AppointmentEntity secondAppointment = saveAppointment(ownerFixture.patient(), secondPractitioner, 2);
        EncounterEntity secondEncounter = saveEncounter(
                ownerFixture.patient(),
                secondPractitioner,
                secondAppointment,
                EncounterStatus.IN_PROGRESS
        );
        User admin = saveUser("admin-med-list@fhirbridge.demo", Role.ADMIN);
        User integrationClient = saveUser("client-med-list@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User noAccessClient = saveUser("client-med-list-no-access@fhirbridge.demo", Role.INTEGRATION_CLIENT);

        patientAccessRepository.save(new PatientAccess(ownerFixture.clinician(), ownerFixture.patient()));
        patientAccessRepository.save(new PatientAccess(secondClinician, ownerFixture.patient()));
        patientAccessRepository.save(new PatientAccess(integrationClient, ownerFixture.patient()));
        saveMedicationRequest(ownerFixture, "Cetirizine");
        saveMedicationRequest(ownerFixture.patient(), secondPractitioner, secondEncounter, "Paracetamol");

        mockMvc.perform(get("/fhir/MedicationRequest")
                        .param("patient", String.valueOf(ownerFixture.patient().getId()))
                .header("Authorization", bearerToken(ownerFixture.clinician())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.type").value("searchset"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.requester.reference")
                        .value("Practitioner/" + ownerFixture.practitioner().getId()));

        mockMvc.perform(get("/fhir/MedicationRequest")
                        .param("patient", String.valueOf(ownerFixture.patient().getId()))
                .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(2));

        mockMvc.perform(get("/fhir/MedicationRequest")
                        .param("patient", String.valueOf(ownerFixture.patient().getId()))
                .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(2));

        mockMvc.perform(get("/fhir/MedicationRequest")
                        .param("patient", String.valueOf(ownerFixture.patient().getId()))
                        .header("Authorization", bearerToken(noAccessClient)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/fhir/MedicationRequest")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("patient query parameter is required"));
    }

    private ClinicalFixture clinicalFixture(String suffix, EncounterStatus encounterStatus) {
        User clinician = saveUser("clinician1-med-" + suffix + "@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("PMED" + Math.abs(suffix.hashCode()));
        PractitionerEntity practitioner = savePractitioner(clinician, "PR-MED-" + suffix.toUpperCase(Locale.ROOT));
        AppointmentEntity appointment = saveAppointment(patient, practitioner, 1);
        EncounterEntity encounter = saveEncounter(patient, practitioner, appointment, encounterStatus);
        return new ClinicalFixture(clinician, patient, practitioner, encounter);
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
        patient.setEmail("aarav@example.com");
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
        practitioner.setEmail("ananya.rao@example.com");
        practitioner.setActive(true);
        return practitionerRepository.save(practitioner);
    }

    private AppointmentEntity saveAppointment(PatientEntity patient, PractitionerEntity practitioner, int dayOffset) {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(LocalDateTime.now()
                .plusDays(dayOffset)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0));
        appointment.setEndTime(appointment.getStartTime().plusMinutes(30));
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointment.setReason("Dermatology consultation");
        return appointmentRepository.save(appointment);
    }

    private EncounterEntity saveEncounter(
            PatientEntity patient,
            PractitionerEntity practitioner,
            AppointmentEntity appointment,
            EncounterStatus status
    ) {
        EncounterEntity encounter = new EncounterEntity();
        encounter.setIdentifier("ENCMED" + appointment.getId());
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

    private MedicationRequestEntity saveMedicationRequest(ClinicalFixture fixture, String medication) {
        return saveMedicationRequest(fixture.patient(), fixture.practitioner(), fixture.encounter(), medication);
    }

    private MedicationRequestEntity saveMedicationRequest(
            PatientEntity patient,
            PractitionerEntity practitioner,
            EncounterEntity encounter,
            String medication
    ) {
        MedicationRequestEntity medicationRequest = new MedicationRequestEntity();
        medicationRequest.setPatient(patient);
        medicationRequest.setPractitioner(practitioner);
        medicationRequest.setEncounter(encounter);
        medicationRequest.setMedication(medication);
        medicationRequest.setDosage("10 mg");
        medicationRequest.setFrequency("Once daily");
        medicationRequest.setDuration("5 days");
        medicationRequest.setInstructions("Take after food");
        medicationRequest.setStatus(MedicationRequestStatus.ACTIVE);
        medicationRequest.setAuthoredOn(LocalDateTime.now());
        return medicationRequestRepository.save(medicationRequest);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }

    private String medicationRequestJson(Long encounterId) throws Exception {
        Map<String, Object> request = validMedicationRequestMap(encounterId);
        return objectMapper.writeValueAsString(request);
    }

    private String invalidMedicationRequestJson(Long encounterId, String missingField) throws Exception {
        Map<String, Object> request = validMedicationRequestMap(encounterId);
        request.remove(missingField);
        return objectMapper.writeValueAsString(request);
    }

    private Map<String, Object> validMedicationRequestMap(Long encounterId) {
        Map<String, Object> request = new HashMap<>();
        request.put("encounterId", encounterId);
        request.put("medication", "Cetirizine");
        request.put("dosage", "10 mg");
        request.put("frequency", "Once daily");
        request.put("duration", "5 days");
        request.put("instructions", "Take after food");
        return request;
    }

    private record ClinicalFixture(
            User clinician,
            PatientEntity patient,
            PractitionerEntity practitioner,
            EncounterEntity encounter
    ) {
    }
}
