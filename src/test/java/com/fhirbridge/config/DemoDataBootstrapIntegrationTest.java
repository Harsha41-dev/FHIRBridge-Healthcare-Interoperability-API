package com.fhirbridge.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.Role;
import com.fhirbridge.repository.AppointmentRepository;
import com.fhirbridge.repository.ConditionRepository;
import com.fhirbridge.repository.EncounterRepository;
import com.fhirbridge.repository.MedicationRequestRepository;
import com.fhirbridge.repository.ObservationRepository;
import com.fhirbridge.repository.PatientAccessRepository;
import com.fhirbridge.repository.PatientRepository;
import com.fhirbridge.repository.PractitionerRepository;
import com.fhirbridge.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:fhirbridge_demo_bootstrap;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "app.demo-data.enabled=true",
        "app.demo-data.visitor-email=visitor@fhirbridge.demo",
        "app.demo-data.visitor-password=DemoPass123"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DemoDataBootstrapIntegrationTest {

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

    @Test
    void createsVisitorUserMeaningfulDemoDataAndAccessGrants() {
        var visitor = userRepository.findByEmailIgnoreCase("visitor@fhirbridge.demo");
        var aarav = patientRepository.findByIdentifier("P-DEMO-001");
        var isha = patientRepository.findByIdentifier("P-DEMO-002");
        var practitioner = practitionerRepository.findByIdentifier("PR-DEMO-001");

        assertThat(visitor).isPresent();
        assertThat(visitor.get().getRole()).isEqualTo(Role.INTEGRATION_CLIENT);
        assertThat(aarav).isPresent();
        assertThat(aarav.get().getFirstName()).isEqualTo("Aarav");
        assertThat(isha).isPresent();
        assertThat(isha.get().getFirstName()).isEqualTo("Isha");
        assertThat(practitioner).isPresent();
        assertThat(practitioner.get().getSpecialization()).isEqualTo("General Medicine");
        assertThat(patientAccessRepository.existsByUserIdAndPatientId(
                visitor.get().getId(),
                aarav.get().getId()
        )).isTrue();
        assertThat(patientAccessRepository.existsByUserIdAndPatientId(
                visitor.get().getId(),
                isha.get().getId()
        )).isTrue();
        assertThat(appointmentRepository.count()).isEqualTo(2);
        assertThat(encounterRepository.count()).isEqualTo(1);
        assertThat(observationRepository.count()).isEqualTo(4);
        assertThat(conditionRepository.count()).isEqualTo(1);
        assertThat(medicationRequestRepository.count()).isEqualTo(1);
    }

    @Test
    void visitorCanLoginAndSearchPermittedDemoPatient() throws Exception {
        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "visitor@fhirbridge.demo",
                                  "password": "DemoPass123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("INTEGRATION_CLIENT"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode login = objectMapper.readTree(loginResponse);
        String token = login.get("accessToken").asText();

        mockMvc.perform(get("/fhir/Patient?name=Aarav&page=0&size=20")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.resourceType").value("Patient"))
                .andExpect(jsonPath("$.entry[0].resource.identifier[0].value").value("P-DEMO-001"));
    }

    @Test
    void visitorCanSearchSeededClinicalResourcesForPermittedPatient() throws Exception {
        Long patientId = patientRepository.findByIdentifier("P-DEMO-001").orElseThrow().getId();
        String token = loginVisitorAndReturnToken();

        mockMvc.perform(get("/fhir/Observation")
                        .param("patient", String.valueOf(patientId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.entry[0].resource.resourceType").value("Observation"));

        mockMvc.perform(get("/fhir/Condition")
                        .param("patient", String.valueOf(patientId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.resourceType").value("Condition"));

        mockMvc.perform(get("/fhir/MedicationRequest")
                        .param("patient", String.valueOf(patientId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.resourceType").value("MedicationRequest"));
    }

    private String loginVisitorAndReturnToken() throws Exception {
        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "visitor@fhirbridge.demo",
                                  "password": "DemoPass123"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode login = objectMapper.readTree(loginResponse);
        return login.get("accessToken").asText();
    }
}
