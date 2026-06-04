package com.fhirbridge.dto;

import com.fhirbridge.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Admin user response. Password hashes are never returned.")
public class UserResponse {

    @Schema(description = "User ID.", example = "2")
    private Long id;

    @Schema(description = "User email.", example = "clinician1@fhirbridge.demo")
    private String email;

    @Schema(description = "User role.", example = "CLINICIAN")
    private Role role;

    @Schema(description = "Whether the account is enabled.", example = "true")
    private boolean enabled;

    public UserResponse() {
    }

    public UserResponse(Long id, String email, Role role, boolean enabled) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.enabled = enabled;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
