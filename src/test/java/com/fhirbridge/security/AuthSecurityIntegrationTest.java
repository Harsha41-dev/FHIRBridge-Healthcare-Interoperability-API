package com.fhirbridge.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityIntegrationTest {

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
    void adminCanCreateClinician() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", "AdminPass123", Role.ADMIN, true);

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("clinician1@fhirbridge.demo", "StrongPass123", Role.CLINICIAN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("clinician1@fhirbridge.demo"))
                .andExpect(jsonPath("$.role").value("CLINICIAN"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void adminCanCreateIntegrationClient() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", "AdminPass123", Role.ADMIN, true);

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("client1@fhirbridge.demo", "StrongPass123", Role.INTEGRATION_CLIENT)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("client1@fhirbridge.demo"))
                .andExpect(jsonPath("$.role").value("INTEGRATION_CLIENT"));
    }

    @Test
    void createdPasswordIsBCryptEncoded() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", "AdminPass123", Role.ADMIN, true);

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("clinician1@fhirbridge.demo", "StrongPass123", Role.CLINICIAN)))
                .andExpect(status().isCreated());

        User createdUser = userRepository.findByEmailIgnoreCase("clinician1@fhirbridge.demo").orElseThrow();
        assertThat(createdUser.getPassword()).isNotEqualTo("StrongPass123");
        assertThat(passwordEncoder.matches("StrongPass123", createdUser.getPassword())).isTrue();
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", "AdminPass123", Role.ADMIN, true);
        saveUser("clinician1@fhirbridge.demo", "StrongPass123", Role.CLINICIAN, true);

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("CLINICIAN1@fhirbridge.demo", "AnotherPass123", Role.CLINICIAN)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Email is already in use"));
    }

    @Test
    void validCredentialsLoginSucceedsAndJwtContainsIdentity() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", "StrongPass123", Role.CLINICIAN, true);

        String responseBody = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("clinician1@fhirbridge.demo", "StrongPass123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.email").value("clinician1@fhirbridge.demo"))
                .andExpect(jsonPath("$.role").value("CLINICIAN"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        String token = response.get("accessToken").asText();

        assertThat(jwtService.extractEmail(token)).isEqualTo("clinician1@fhirbridge.demo");
        assertThat(jwtService.extractUserId(token)).isEqualTo(clinician.getId());
        assertThat(jwtService.extractRole(token)).isEqualTo("CLINICIAN");
    }

    @Test
    void wrongPasswordFailsLogin() throws Exception {
        saveUser("clinician1@fhirbridge.demo", "StrongPass123", Role.CLINICIAN, true);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("clinician1@fhirbridge.demo", "WrongPass123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Invalid email or password"));
    }

    @Test
    void disabledUserCannotLogin() throws Exception {
        saveUser("clinician1@fhirbridge.demo", "StrongPass123", Role.CLINICIAN, false);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("clinician1@fhirbridge.demo", "StrongPass123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Invalid email or password"));
    }

    @Test
    void missingJwtOnProtectedEndpointReturns401() throws Exception {
        mockMvc.perform(post("/api/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("clinician1@fhirbridge.demo", "StrongPass123", Role.CLINICIAN)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Authentication required"));
    }

    @Test
    void clinicianCannotAccessAdminEndpoint() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", "StrongPass123", Role.CLINICIAN, true);

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("other@fhirbridge.demo", "StrongPass123", Role.CLINICIAN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void integrationClientCannotAccessAdminEndpoint() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", "StrongPass123", Role.INTEGRATION_CLIENT, true);

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", bearerToken(integrationClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("other@fhirbridge.demo", "StrongPass123", Role.CLINICIAN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void validJwtAllowsAdminToAccessProtectedEndpoint() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", "AdminPass123", Role.ADMIN, true);

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createUserJson("admin2@fhirbridge.demo", "StrongPass123", Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    private User saveUser(String email, String rawPassword, Role role, boolean enabled) {
        User user = new User(
                email.trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode(rawPassword),
                role
        );
        user.setEnabled(enabled);
        return userRepository.save(user);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }

    private String loginJson(String email, String password) throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("email", email);
        request.put("password", password);
        return objectMapper.writeValueAsString(request);
    }

    private String createUserJson(String email, String password, Role role) throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("email", email);
        request.put("password", password);
        request.put("role", role.name());
        return objectMapper.writeValueAsString(request);
    }
}
