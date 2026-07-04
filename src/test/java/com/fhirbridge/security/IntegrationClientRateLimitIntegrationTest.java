package com.fhirbridge.security;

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
import com.fhirbridge.service.RateLimitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Locale;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.rate-limit.requests-per-minute=2",
        "app.rate-limit.retry-after-seconds=60"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IntegrationClientRateLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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

    @Autowired
    private RateLimitService rateLimitService;

    @BeforeEach
    void cleanDatabaseAndBuckets() {
        rateLimitService.clearBuckets();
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
    void integrationClientRequestsWithinLimitAreAllowedAndExcessRequestReturns429() throws Exception {
        User integrationClient = saveUser("client-limit@fhirbridge.demo", Role.INTEGRATION_CLIENT);

        mockMvc.perform(get("/fhir/Practitioner")
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/Practitioner")
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/Practitioner")
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].severity").value("error"))
                .andExpect(jsonPath("$.issue[0].code").value("throttled"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Rate limit exceeded"));
    }

    @Test
    void adminAndClinicianAreNotRateLimited() throws Exception {
        User admin = saveUser("admin-no-limit@fhirbridge.demo", Role.ADMIN);
        User clinician = saveUser("clinician-no-limit@fhirbridge.demo", Role.CLINICIAN);

        for (int requestNumber = 0; requestNumber < 3; requestNumber++) {
            mockMvc.perform(get("/fhir/Practitioner")
                            .header("Authorization", bearerToken(admin)))
                    .andExpect(status().isOk());
        }

        for (int requestNumber = 0; requestNumber < 3; requestNumber++) {
            mockMvc.perform(get("/fhir/Practitioner")
                            .header("Authorization", bearerToken(clinician)))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void integrationClientsHaveIndependentBuckets() throws Exception {
        User clientA = saveUser("client-a@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User clientB = saveUser("client-b@fhirbridge.demo", Role.INTEGRATION_CLIENT);

        mockMvc.perform(get("/fhir/Practitioner")
                        .header("Authorization", bearerToken(clientA)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/Practitioner")
                        .header("Authorization", bearerToken(clientA)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/fhir/Practitioner")
                        .header("Authorization", bearerToken(clientA)))
                .andExpect(status().isTooManyRequests());

        mockMvc.perform(get("/fhir/Practitioner")
                        .header("Authorization", bearerToken(clientB)))
                .andExpect(status().isOk());
    }

    @Test
    void missingJwtStillReturns401InsteadOf429() throws Exception {
        mockMvc.perform(get("/fhir/Practitioner"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("login"))
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Authentication required"));
    }

    private User saveUser(String email, Role role) {
        User user = new User(
                email.trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode("StrongPass123"),
                role
        );
        return userRepository.save(user);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }
}
