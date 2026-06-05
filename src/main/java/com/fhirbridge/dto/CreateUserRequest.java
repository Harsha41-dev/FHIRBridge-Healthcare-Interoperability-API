package com.fhirbridge.dto;

import com.fhirbridge.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "ADMIN-only request for creating a FHIRBridge user.")
public class CreateUserRequest {

    @NotBlank
    @Email
    @Schema(description = "Unique user email.", example = "clinician1@fhirbridge.demo")
    private String email;

    @NotBlank
    @Size(min = 8, max = 72)
    @Schema(description = "Password stored as BCrypt hash.", example = "ConfiguredUserPassword123!", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String password;

    @NotNull
    @Schema(description = "User role.", example = "CLINICIAN", allowableValues = {"ADMIN", "CLINICIAN", "INTEGRATION_CLIENT"})
    private Role role;

    public CreateUserRequest() {
    }

    public CreateUserRequest(String email, String password, Role role) {
        this.email = email;
        this.password = password;
        this.role = role;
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

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
