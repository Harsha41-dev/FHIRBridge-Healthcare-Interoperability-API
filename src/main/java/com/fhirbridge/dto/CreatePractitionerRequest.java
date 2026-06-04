package com.fhirbridge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Request for creating a Practitioner linked to an existing CLINICIAN user.")
public class CreatePractitionerRequest {

    @NotNull
    @Schema(description = "Existing CLINICIAN user ID to link.", example = "2")
    private Long userId;

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Unique Practitioner identifier.", example = "PR1005")
    private String identifier;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "Practitioner given name.", example = "Ananya")
    private String firstName;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "Practitioner family name.", example = "Rao")
    private String lastName;

    @NotBlank
    @Size(max = 120)
    @Schema(description = "Simple specialization text.", example = "Dermatology")
    private String specialization;

    @NotBlank
    @Size(max = 120)
    @Schema(description = "Unique license number.", example = "LIC-2026-1005")
    private String licenseNumber;

    @Size(max = 30)
    @Schema(description = "Phone number.", example = "9000000001")
    private String phone;

    @Email
    @Size(max = 255)
    @Schema(description = "Email address.", example = "ananya.rao@example.com")
    private String email;

    public CreatePractitionerRequest() {
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
