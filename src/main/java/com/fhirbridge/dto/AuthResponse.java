package com.fhirbridge.dto;

import com.fhirbridge.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "JWT authentication response.")
public class AuthResponse {

    @Schema(description = "JWT access token. Use it in Swagger Authorize as the Bearer token.", example = "eyJhbGciOiJIUzI1NiJ9.demo")
    private String accessToken;

    @Schema(description = "Token type.", example = "Bearer")
    private String tokenType;

    @Schema(description = "Authenticated user ID.", example = "2")
    private Long userId;

    @Schema(description = "Authenticated user email.", example = "clinician1@fhirbridge.demo")
    private String email;

    @Schema(description = "Authenticated user role.", example = "CLINICIAN")
    private Role role;

    public AuthResponse() {
    }

    public AuthResponse(String accessToken, String tokenType, Long userId, String email, Role role) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.userId = userId;
        this.email = email;
        this.role = role;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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
}
