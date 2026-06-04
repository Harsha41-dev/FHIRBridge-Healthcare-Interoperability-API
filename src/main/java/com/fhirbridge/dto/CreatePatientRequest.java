package com.fhirbridge.dto;

import com.fhirbridge.entity.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Synthetic Patient create request.")
public class CreatePatientRequest {

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Unique local patient identifier.", example = "P10010")
    private String identifier;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "Patient given name.", example = "Aarav")
    private String firstName;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "Patient family name.", example = "Sharma")
    private String lastName;

    @NotNull
    @Schema(description = "Administrative gender.", example = "MALE")
    private Gender gender;

    @NotNull
    @Past
    @Schema(description = "Birth date.", example = "2002-05-14")
    private LocalDate birthDate;

    @Size(max = 30)
    @Schema(description = "Phone number.", example = "9000000000")
    private String phone;

    @Email
    @Size(max = 255)
    @Schema(description = "Email address.", example = "aarav@example.com")
    private String email;

    @Size(max = 500)
    @Schema(description = "Simple address text.", example = "Hyderabad")
    private String address;

    public CreatePatientRequest() {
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

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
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

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
