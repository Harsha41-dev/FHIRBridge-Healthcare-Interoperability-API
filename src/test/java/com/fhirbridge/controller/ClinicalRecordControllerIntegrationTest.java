package com.fhirbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.ClinicalStatus;
import com.fhirbridge.entity.ConditionEntity;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.ObservationEntity;
import com.fhirbridge.entity.ObservationStatus;
import com.fhirbridge.entity.PatientAccess;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.entity.User;
import com.fhirbridge.entity.VerificationStatus;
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

import java.math.BigDecimal;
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
class ClinicalRecordControllerIntegrationTest {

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
    void owningClinicianCreatesObservationForInProgressEncounter() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));

        String responseBody = mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(fixture.encounter().getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("Observation"))
                .andExpect(jsonPath("$.status").value("final"))
                .andExpect(jsonPath("$.code.coding[0].code").value("body-temperature"))
                .andExpect(jsonPath("$.subject.reference").value("Patient/" + fixture.patient().getId()))
                .andExpect(jsonPath("$.encounter.reference").value("Encounter/" + fixture.encounter().getId()))
                .andExpect(jsonPath("$.performer[0].reference").value("Practitioner/" + fixture.practitioner().getId()))
                .andExpect(jsonPath("$.effectiveDateTime").exists())
                .andExpect(jsonPath("$.valueQuantity.value").value(37.2))
                .andExpect(jsonPath("$.valueQuantity.unit").value("C"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.get("id").isTextual()).isTrue();

        ObservationEntity observation = observationRepository.findAll().get(0);
        assertThat(observation.getPatient().getId()).isEqualTo(fixture.patient().getId());
        assertThat(observation.getPractitioner().getId()).isEqualTo(fixture.practitioner().getId());
        assertThat(observation.getEffectiveDateTime()).isNotNull();
    }

    @Test
    void wrongClinicianCannotCreateObservation() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        User wrongClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        savePractitioner(wrongClinician, "PR2005");
        patientAccessRepository.save(new PatientAccess(wrongClinician, fixture.patient()));

        mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(wrongClinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void clinicianWithoutPatientAccessCannotCreateObservation() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);

        mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void adminAndIntegrationClientCannotCreateObservation() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        patientAccessRepository.save(new PatientAccess(integrationClient, fixture.patient()));

        mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(integrationClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void observationCreateRequiresExistingInProgressEncounterAndValidRequest() throws Exception {
        ClinicalFixture finishedFixture = clinicalFixture(EncounterStatus.FINISHED);
        patientAccessRepository.save(new PatientAccess(finishedFixture.clinician(), finishedFixture.patient()));

        mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(finishedFixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(finishedFixture.encounter().getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Clinical records can only be added to an IN_PROGRESS encounter"));

        mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(finishedFixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(observationJson(999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Encounter not found"));

        mockMvc.perform(post("/fhir/Observation")
                        .header("Authorization", bearerToken(finishedFixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidObservationJson(finishedFixture.encounter().getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void observationReadAndPatientQueryRespectAuthorization() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User wrongClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        savePractitioner(wrongClinician, "PR2005");
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));
        patientAccessRepository.save(new PatientAccess(integrationClient, fixture.patient()));
        patientAccessRepository.save(new PatientAccess(wrongClinician, fixture.patient()));
        ObservationEntity observation = saveObservation(fixture);

        mockMvc.perform(get("/fhir/Observation/{id}", observation.getId())
                        .header("Authorization", bearerToken(fixture.clinician())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(String.valueOf(observation.getId())));

        mockMvc.perform(get("/fhir/Observation/{id}", observation.getId())
                        .header("Authorization", bearerToken(wrongClinician)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/fhir/Observation/{id}", observation.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/Observation")
                .param("patient", String.valueOf(fixture.patient().getId()))
                .header("Authorization", bearerToken(fixture.clinician())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void owningClinicianCreatesConditionForInProgressEncounter() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));

        String responseBody = mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conditionJson(fixture.encounter().getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("Condition"))
                .andExpect(jsonPath("$.clinicalStatus.text").value("active"))
                .andExpect(jsonPath("$.verificationStatus.text").value("confirmed"))
                .andExpect(jsonPath("$.code.coding[0].code").value("J06.9"))
                .andExpect(jsonPath("$.subject.reference").value("Patient/" + fixture.patient().getId()))
                .andExpect(jsonPath("$.encounter.reference").value("Encounter/" + fixture.encounter().getId()))
                .andExpect(jsonPath("$.asserter.reference").value("Practitioner/" + fixture.practitioner().getId()))
                .andExpect(jsonPath("$.recordedDate").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.get("id").isTextual()).isTrue();

        ConditionEntity condition = conditionRepository.findAll().get(0);
        assertThat(condition.getPatient().getId()).isEqualTo(fixture.patient().getId());
        assertThat(condition.getPractitioner().getId()).isEqualTo(fixture.practitioner().getId());
        assertThat(condition.getRecordedDate()).isNotNull();
    }

    @Test
    void conditionCreateAuthorizationAndEncounterRulesAreEnforced() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        User wrongClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        savePractitioner(wrongClinician, "PR2005");
        patientAccessRepository.save(new PatientAccess(wrongClinician, fixture.patient()));

        mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(wrongClinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conditionJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conditionJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden());

        ClinicalFixture finishedFixture = clinicalFixture(EncounterStatus.FINISHED);
        patientAccessRepository.save(new PatientAccess(finishedFixture.clinician(), finishedFixture.patient()));

        mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(finishedFixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conditionJson(finishedFixture.encounter().getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminAndIntegrationClientCannotCreateCondition() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        patientAccessRepository.save(new PatientAccess(integrationClient, fixture.patient()));

        mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conditionJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(integrationClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conditionJson(fixture.encounter().getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void conditionCreateRequiresExistingEncounterAndValidRequest() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));

        mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conditionJson(999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Encounter not found"));

        mockMvc.perform(post("/fhir/Condition")
                        .header("Authorization", bearerToken(fixture.clinician()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidConditionJson(fixture.encounter().getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void conditionReadAndPatientQueryRespectAuthorization() throws Exception {
        ClinicalFixture fixture = clinicalFixture(EncounterStatus.IN_PROGRESS);
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User wrongClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        savePractitioner(wrongClinician, "PR2005");
        patientAccessRepository.save(new PatientAccess(fixture.clinician(), fixture.patient()));
        patientAccessRepository.save(new PatientAccess(integrationClient, fixture.patient()));
        patientAccessRepository.save(new PatientAccess(wrongClinician, fixture.patient()));
        ConditionEntity condition = saveCondition(fixture);

        mockMvc.perform(get("/fhir/Condition/{id}", condition.getId())
                        .header("Authorization", bearerToken(fixture.clinician())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(String.valueOf(condition.getId())));

        mockMvc.perform(get("/fhir/Condition/{id}", condition.getId())
                        .header("Authorization", bearerToken(wrongClinician)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/fhir/Condition/{id}", condition.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/Condition")
                .param("patient", String.valueOf(fixture.patient().getId()))
                .header("Authorization", bearerToken(fixture.clinician())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1));
    }

    private ClinicalFixture clinicalFixture(EncounterStatus encounterStatus) {
        User clinician = saveUser("clinician1-" + encounterStatus.name().toLowerCase(Locale.ROOT) + "@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P" + Math.abs(clinician.getEmail().hashCode()));
        PractitionerEntity practitioner = savePractitioner(clinician, "PR" + clinician.getId());
        AppointmentEntity appointment = saveAppointment(patient, practitioner);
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

    private AppointmentEntity saveAppointment(PatientEntity patient, PractitionerEntity practitioner) {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0));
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
        encounter.setIdentifier("ENC" + appointment.getId());
        encounter.setPatient(patient);
        encounter.setPractitioner(practitioner);
        encounter.setAppointment(appointment);
        encounter.setStatus(status);
        encounter.setStartTime(LocalDateTime.now().minusMinutes(10));
        encounter.setEncounterType("OUTPATIENT");
        if (status == EncounterStatus.FINISHED) {
            encounter.setEndTime(LocalDateTime.now());
        }
        return encounterRepository.save(encounter);
    }

    private ObservationEntity saveObservation(ClinicalFixture fixture) {
        ObservationEntity observation = new ObservationEntity();
        observation.setPatient(fixture.patient());
        observation.setPractitioner(fixture.practitioner());
        observation.setEncounter(fixture.encounter());
        observation.setCode("body-temperature");
        observation.setDisplay("Body Temperature");
        observation.setValue(new BigDecimal("37.2"));
        observation.setUnit("C");
        observation.setStatus(ObservationStatus.FINAL);
        observation.setEffectiveDateTime(LocalDateTime.now());
        return observationRepository.save(observation);
    }

    private ConditionEntity saveCondition(ClinicalFixture fixture) {
        ConditionEntity condition = new ConditionEntity();
        condition.setPatient(fixture.patient());
        condition.setPractitioner(fixture.practitioner());
        condition.setEncounter(fixture.encounter());
        condition.setCode("J06.9");
        condition.setDisplay("Acute upper respiratory infection");
        condition.setClinicalStatus(ClinicalStatus.ACTIVE);
        condition.setVerificationStatus(VerificationStatus.CONFIRMED);
        condition.setRecordedDate(LocalDateTime.now());
        return conditionRepository.save(condition);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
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

    private String invalidObservationJson(Long encounterId) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("encounterId", encounterId);
        request.put("code", "body-temperature");
        request.put("display", "Body Temperature");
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

    private String invalidConditionJson(Long encounterId) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("encounterId", encounterId);
        request.put("code", "J06.9");
        request.put("clinicalStatus", "ACTIVE");
        request.put("verificationStatus", "CONFIRMED");
        return objectMapper.writeValueAsString(request);
    }

    private record ClinicalFixture(
            User clinician,
            PatientEntity patient,
            PractitionerEntity practitioner,
            EncounterEntity encounter
    ) {
    }
}
