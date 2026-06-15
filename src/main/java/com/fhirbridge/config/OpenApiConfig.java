package com.fhirbridge.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI fhirBridgeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FHIRBridge API")
                        .version("1.0")
                        .description("""
                                Educational healthcare interoperability API implementing a simplified FHIR R4-style subset.
                                FHIRBridge demonstrates Java, Spring Boot, REST, PostgreSQL, JWT security, caching,
                                rate limiting, idempotency, audit logging, and selected FHIR-style resource concepts.

                                Visitor demo flow:
                                1. Open POST /api/auth/login and log in with the public demo credentials shared with the demo.
                                2. Copy accessToken from the login response.
                                3. Click Authorize and paste the token.
                                4. Try GET /fhir/Patient?name=Aarav&page=0&size=20 to view a permitted fake Patient Bundle.
                                5. Use the returned Patient id with GET /fhir/Observation?patient={id},
                                   GET /fhir/Condition?patient={id}, and GET /fhir/MedicationRequest?patient={id}.

                                Public resume demos should use an INTEGRATION_CLIENT demo account with read/search
                                access only to fake/synthetic demo data. Do not publish ADMIN credentials.

                                Authenticated INTEGRATION_CLIENT requests under /fhir/** are rate limited to 100 requests
                                per minute by default using an in-memory per-application-instance bucket.
                                It is not a certified clinical system and must not be used for real patient care.
                                """)
                        .contact(new Contact()
                                .name("FHIRBridge Demo")
                                .url("https://fhirbridge.demo"))
                        .license(new License()
                                .name("Educational project")))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the JWT access token returned from /api/auth/login.")));
    }
}
