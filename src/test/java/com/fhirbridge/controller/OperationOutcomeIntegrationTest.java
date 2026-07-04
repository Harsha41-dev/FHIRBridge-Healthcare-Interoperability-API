package com.fhirbridge.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientEntity;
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
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OperationOutcomeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PatientAccessRepository patientAccessRepository;

    @Autowired
    private PractitionerRepository practitionerRepository;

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
    void invalidPatientRequestReturnsOperationOutcomeWithFieldExpressions() throws Exception {
        User admin = saveUser("admin-validation@fhirbridge.demo", Role.ADMIN);

        mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPatientJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].severity").value("error"))
                .andExpect(jsonPath("$.issue[0].code").value("invalid"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("must not be blank"))
                .andExpect(jsonPath("$.issue[0].expression[0]").value("firstName"))
                .andExpect(jsonPath("$.issue[1].code").value("invalid"))
                .andExpect(jsonPath("$.issue[1].expression[0]").value("identifier"));
    }

    @Test
    void malformedJsonAndInvalidEnumReturnSafeOperationOutcome() throws Exception {
        User admin = saveUser("admin-malformed@fhirbridge.demo", Role.ADMIN);

        mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("invalid"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Malformed or invalid request body"))
                .andExpect(jsonPath("$.issue[0].diagnostics", not(containsString("JsonParseException"))));

        mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientJson("P10010", "ALIEN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("invalid"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Malformed or invalid request body"));
    }

    @Test
    void invalidQueryParameterReturnsOperationOutcomeWithoutInternalDetails() throws Exception {
        User admin = saveUser("admin-query@fhirbridge.demo", Role.ADMIN);

        mockMvc.perform(get("/fhir/Patient")
                        .param("birthdate", "not-a-date")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("invalid"))
                .andExpect(jsonPath("$.issue[0].diagnostics", startsWith("Invalid value for parameter:")))
                .andExpect(jsonPath("$.issue[0].diagnostics", not(containsString("java."))));
    }

    @Test
    void missingAndInvalidJwtReturnLoginOperationOutcome() throws Exception {
        mockMvc.perform(get("/fhir/Patient/999"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].severity").value("error"))
                .andExpect(jsonPath("$.issue[0].code").value("login"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Authentication required"));

        mockMvc.perform(get("/fhir/Patient/999")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("login"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Authentication required"));
    }

    @Test
    void endpointRoleAndPatientLevelDenialsReturnForbiddenOperationOutcome() throws Exception {
        User clinician = saveUser("clinician-denied@fhirbridge.demo", Role.CLINICIAN);
        User integrationClient = saveUser("client-denied@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        PatientEntity patient = savePatient("P20010");

        mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientJson("P20011", "MALE")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("forbidden"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));

        mockMvc.perform(get("/fhir/Patient/{id}", patient.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("forbidden"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void notFoundAndConflictReturnOperationOutcomeWithCorrectCodes() throws Exception {
        User admin = saveUser("admin-status@fhirbridge.demo", Role.ADMIN);
        savePatient("P30010");

        mockMvc.perform(get("/fhir/Patient/999999")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("not-found"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Patient not found"));

        mockMvc.perform(post("/fhir/Patient")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientJson("P30010", "MALE")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("conflict"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Patient identifier already exists"));
    }

    @Test
    void emptySearchStillReturnsBundleInsteadOfOperationOutcome() throws Exception {
        User admin = saveUser("admin-empty-search@fhirbridge.demo", Role.ADMIN);

        mockMvc.perform(get("/fhir/Patient")
                        .param("name", "DoesNotExist")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.type").value("searchset"))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.entry.length()").value(0));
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

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }

    private String invalidPatientJson() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("identifier", "");
        request.put("firstName", "");
        request.put("lastName", "Sharma");
        request.put("gender", "MALE");
        request.put("birthDate", "2002-05-14");
        request.put("phone", "9000000000");
        request.put("email", "aarav@example.com");
        request.put("address", "Hyderabad");
        return objectMapper.writeValueAsString(request);
    }

    private String patientJson(String identifier, String gender) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("identifier", identifier);
        request.put("firstName", "Aarav");
        request.put("lastName", "Sharma");
        request.put("gender", gender);
        request.put("birthDate", "2002-05-14");
        request.put("phone", "9000000000");
        request.put("email", "aarav@example.com");
        request.put("address", "Hyderabad");
        return objectMapper.writeValueAsString(request);
    }
}
