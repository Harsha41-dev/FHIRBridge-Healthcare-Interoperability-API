package com.fhirbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientAccess;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.entity.User;
import com.fhirbridge.mapper.PatientMapper;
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
class PatientControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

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
    private PatientRepository patientRepository;

    @Autowired
    private PatientAccessRepository patientAccessRepository;

    @Autowired
    private PractitionerRepository practitionerRepository;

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
    void adminCreatesPatientAndReceivesFhirPatientResponse() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);

        String responseBody = mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientJson("P10010", "aarav@example.com", LocalDate.of(2002, 5, 14))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("Patient"))
                .andExpect(jsonPath("$.identifier[0].system").value(PatientMapper.PATIENT_IDENTIFIER_SYSTEM))
                .andExpect(jsonPath("$.identifier[0].value").value("P10010"))
                .andExpect(jsonPath("$.name[0].family").value("Sharma"))
                .andExpect(jsonPath("$.name[0].given[0]").value("Aarav"))
                .andExpect(jsonPath("$.gender").value("male"))
                .andExpect(jsonPath("$.birthDate").value("2002-05-14"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.get("id").isTextual()).isTrue();
    }

    @Test
    void duplicateIdentifierReturns409() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        savePatient("P10010");

        mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientJson("P10010", "aarav@example.com", LocalDate.of(2002, 5, 14))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Patient identifier already exists"));
    }

    @Test
    void invalidEmailReturns400() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);

        mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientJson("P10010", "not-an-email", LocalDate.of(2002, 5, 14))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void futureBirthDateReturns400() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);

        mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientJson("P10010", "aarav@example.com", LocalDate.now().plusDays(1))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingPatientReturns404() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);

        mockMvc.perform(get("/fhir/Patient/999")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Patient not found"));
    }

    @Test
    void unauthenticatedGetReturns401() throws Exception {
        PatientEntity patient = savePatient("P10010");

        mockMvc.perform(get("/fhir/Patient/{id}", patient.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Authentication required"));
    }

    @Test
    void adminRetrievesAnyPatient() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");

        mockMvc.perform(get("/fhir/Patient/{id}", patient.getId())
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Patient"))
                .andExpect(jsonPath("$.identifier[0].value").value("P10010"));
    }

    @Test
    void permittedClinicianRetrievesPatient() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        patientAccessRepository.save(new PatientAccess(clinician, patient));

        mockMvc.perform(get("/fhir/Patient/{id}", patient.getId())
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(String.valueOf(patient.getId())));
    }

    @Test
    void unpermittedClinicianCannotRetrievePatient() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");

        mockMvc.perform(get("/fhir/Patient/{id}", patient.getId())
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void permittedIntegrationClientRetrievesPatient() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        PatientEntity patient = savePatient("P10010");
        patientAccessRepository.save(new PatientAccess(integrationClient, patient));

        mockMvc.perform(get("/fhir/Patient/{id}", patient.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identifier[0].value").value("P10010"));
    }

    @Test
    void unpermittedIntegrationClientCannotRetrievePatient() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        PatientEntity patient = savePatient("P10010");

        mockMvc.perform(get("/fhir/Patient/{id}", patient.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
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

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }

    private String patientJson(String identifier, String email, LocalDate birthDate) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("identifier", identifier);
        request.put("firstName", "Aarav");
        request.put("lastName", "Sharma");
        request.put("gender", "MALE");
        request.put("birthDate", birthDate.toString());
        request.put("phone", "9000000000");
        request.put("email", email);
        request.put("address", "Hyderabad");
        return objectMapper.writeValueAsString(request);
    }
}
