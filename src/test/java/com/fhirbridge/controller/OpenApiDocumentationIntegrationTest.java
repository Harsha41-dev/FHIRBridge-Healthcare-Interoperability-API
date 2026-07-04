package com.fhirbridge.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDocumentationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsArePublicAndDocumentBearerJwtSecurity() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("FHIRBridge API"))
                .andExpect(jsonPath("$.info.version").value("1.0"))
                .andExpect(jsonPath("$.info.description").value(org.hamcrest.Matchers.containsString("simplified FHIR R4-style")))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"));
    }

    @Test
    void swaggerUiIndexIsPublic() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void apiDocsContainImportantImplementedPaths() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists())
                .andExpect(jsonPath("$.paths['/fhir/Patient'].get").exists())
                .andExpect(jsonPath("$.paths['/fhir/Practitioner'].get").exists())
                .andExpect(jsonPath("$.paths['/fhir/Appointment'].post").exists())
                .andExpect(jsonPath("$.paths['/fhir/Encounter'].post").exists())
                .andExpect(jsonPath("$.paths['/fhir/Observation'].post").exists())
                .andExpect(jsonPath("$.paths['/fhir/Condition'].post").exists())
                .andExpect(jsonPath("$.paths['/fhir/MedicationRequest'].post").exists())
                .andExpect(jsonPath("$.paths['/api/admin/audit-logs'].get").exists());
    }

    @Test
    void medicationRequestPostDocumentsIdempotencyKeyHeader() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/fhir/MedicationRequest'].post.parameters[?(@.name == 'Idempotency-Key')].in")
                        .value(hasItem("header")))
                .andExpect(jsonPath("$.paths['/fhir/MedicationRequest'].post.responses['200']")
                        .exists())
                .andExpect(jsonPath("$.paths['/fhir/MedicationRequest'].post.responses['201']")
                        .exists());
    }

    @Test
    void apiDocsContainBundleAndOperationOutcomeSchemasAndResourceTags() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.BundleResponse").exists())
                .andExpect(jsonPath("$.components.schemas.OperationOutcomeResponse").exists())
                .andExpect(jsonPath("$.components.schemas.OperationOutcomeIssue.properties.code.example")
                        .value("not-found"))
                .andExpect(jsonPath("$.tags[*].name", hasItem("Patient")))
                .andExpect(jsonPath("$.tags[*].name", hasItem("MedicationRequest")))
                .andExpect(jsonPath("$.tags[*].name", hasItem("Admin Audit Logs")));
    }

    @Test
    void fhirEndpointsDocumentRateLimitResponse() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/fhir/Patient/{id}'].get.responses['429']").exists())
                .andExpect(jsonPath("$.paths['/fhir/MedicationRequest/{id}'].get.responses['429']").exists());
    }
}
