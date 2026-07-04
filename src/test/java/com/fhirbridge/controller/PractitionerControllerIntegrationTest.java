package com.fhirbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.entity.User;
import com.fhirbridge.mapper.PractitionerMapper;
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
class PractitionerControllerIntegrationTest {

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
    void adminCreatesPractitionerLinkedToClinician() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN, true);
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, true);

        String responseBody = mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(clinician.getId(), "PR1005", "LIC-2026-1005")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("Practitioner"))
                .andExpect(jsonPath("$.identifier[0].system").value(PractitionerMapper.PRACTITIONER_IDENTIFIER_SYSTEM))
                .andExpect(jsonPath("$.identifier[0].value").value("PR1005"))
                .andExpect(jsonPath("$.name[0].family").value("Rao"))
                .andExpect(jsonPath("$.name[0].given[0]").value("Ananya"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.qualification[0].code.text").value("Dermatology"))
                .andExpect(jsonPath("$.qualification[0].identifier[0].value").value("LIC-2026-1005"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.get("id").isTextual()).isTrue();
        assertThat(practitionerRepository.findByUserId(clinician.getId())).isPresent();
    }

    @Test
    void adminCannotLinkPractitionerToAdminUser() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN, true);

        mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(admin.getId(), "PR1005", "LIC-2026-1005")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Practitioner can only be linked to a CLINICIAN user"));
    }

    @Test
    void adminCannotLinkPractitionerToIntegrationClient() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN, true);
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT, true);

        mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(integrationClient.getId(), "PR1005", "LIC-2026-1005")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Practitioner can only be linked to a CLINICIAN user"));
    }

    @Test
    void missingUserReturns404() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN, true);

        mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(999L, "PR1005", "LIC-2026-1005")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("User not found"));
    }

    @Test
    void disabledClinicianCannotBeLinkedToPractitioner() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN, true);
        User disabledClinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, false);

        mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(disabledClinician.getId(), "PR1005", "LIC-2026-1005")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Practitioner user must be enabled"));
    }

    @Test
    void duplicatePractitionerIdentifierReturns409() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN, true);
        User clinician1 = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, true);
        User clinician2 = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN, true);
        savePractitioner(clinician1, "PR1005", "LIC-2026-1005", true);

        mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(clinician2.getId(), "PR1005", "LIC-2026-2005")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Practitioner identifier already exists"));
    }

    @Test
    void duplicateLicenseNumberReturns409() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN, true);
        User clinician1 = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, true);
        User clinician2 = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN, true);
        savePractitioner(clinician1, "PR1005", "LIC-2026-1005", true);

        mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(clinician2.getId(), "PR2005", "LIC-2026-1005")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Practitioner license number already exists"));
    }

    @Test
    void sameClinicianUserCannotBeLinkedTwice() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN, true);
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, true);
        savePractitioner(clinician, "PR1005", "LIC-2026-1005", true);

        mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(clinician.getId(), "PR2005", "LIC-2026-2005")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("User already has a practitioner profile"));
    }

    @Test
    void nonAdminCannotCreatePractitioner() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, true);

        mockMvc.perform(post("/fhir/Practitioner")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(clinician.getId(), "PR1005", "LIC-2026-1005")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void unauthenticatedCreateReturns401() throws Exception {
        mockMvc.perform(post("/fhir/Practitioner")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practitionerJson(1L, "PR1005", "LIC-2026-1005")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Authentication required"));
    }

    @Test
    void authenticatedUserRetrievesPractitioner() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT, true);
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, true);
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005", "LIC-2026-1005", true);

        mockMvc.perform(get("/fhir/Practitioner/{id}", practitioner.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Practitioner"))
                .andExpect(jsonPath("$.identifier[0].value").value("PR1005"));
    }

    @Test
    void listingReturnsOnlyActivePractitioners() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT, true);
        User clinician1 = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, true);
        User clinician2 = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN, true);
        savePractitioner(clinician1, "PR1005", "LIC-2026-1005", true);
        savePractitioner(clinician2, "PR2005", "LIC-2026-2005", false);

        mockMvc.perform(get("/fhir/Practitioner")
                .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.type").value("searchset"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.identifier[0].value").value("PR1005"));
    }

    @Test
    void repositoryFindByUserIdReturnsLinkedPractitioner() {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN, true);
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005", "LIC-2026-1005", true);

        PractitionerEntity linkedPractitioner = practitionerRepository.findByUserId(clinician.getId()).orElseThrow();
        assertThat(linkedPractitioner.getId()).isEqualTo(practitioner.getId());
    }

    private User saveUser(String email, Role role, boolean enabled) {
        User user = new User(
                email.trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode("StrongPass123"),
                role
        );
        user.setEnabled(enabled);
        return userRepository.save(user);
    }

    private PractitionerEntity savePractitioner(
            User user,
            String identifier,
            String licenseNumber,
            boolean active
    ) {
        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setUser(user);
        practitioner.setIdentifier(identifier);
        practitioner.setFirstName("Ananya");
        practitioner.setLastName("Rao");
        practitioner.setSpecialization("Dermatology");
        practitioner.setLicenseNumber(licenseNumber);
        practitioner.setPhone("9000000001");
        practitioner.setEmail("ananya.rao@example.com");
        practitioner.setActive(active);
        return practitionerRepository.save(practitioner);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }

    private String practitionerJson(Long userId, String identifier, String licenseNumber) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("userId", userId);
        request.put("identifier", identifier);
        request.put("firstName", "Ananya");
        request.put("lastName", "Rao");
        request.put("specialization", "Dermatology");
        request.put("licenseNumber", licenseNumber);
        request.put("phone", "9000000001");
        request.put("email", "ananya.rao@example.com");
        return objectMapper.writeValueAsString(request);
    }
}
