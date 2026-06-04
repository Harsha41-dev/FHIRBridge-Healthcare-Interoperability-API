package com.fhirbridge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Login request for an admin-created FHIRBridge user.")
public class LoginRequest {

    @NotBlank
    @Email
    @Schema(description = "User email address.", example = "clinician1@fhirbridge.demo")
    private String email;

    @NotBlank
    @Schema(description = "User password.", example = "ConfiguredDemoPassword123!", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String password;

    public LoginRequest() {
    }

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
