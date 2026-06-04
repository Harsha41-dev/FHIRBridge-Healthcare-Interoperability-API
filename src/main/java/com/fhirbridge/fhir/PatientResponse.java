package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Simplified FHIR R4-style Patient response.")
public class PatientResponse {

    private String resourceType = "Patient";
    private String id;
    private List<IdentifierDto> identifier;
    private List<HumanNameDto> name;
    private String gender;
    private LocalDate birthDate;
    private List<ContactPointDto> telecom;
    private List<AddressDto> address;

    public PatientResponse() {
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public List<IdentifierDto> getIdentifier() {
        return identifier;
    }

    public void setIdentifier(List<IdentifierDto> identifier) {
        this.identifier = identifier;
    }

    public List<HumanNameDto> getName() {
        return name;
    }

    public void setName(List<HumanNameDto> name) {
        this.name = name;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public List<ContactPointDto> getTelecom() {
        return telecom;
    }

    public void setTelecom(List<ContactPointDto> telecom) {
        this.telecom = telecom;
    }

    public List<AddressDto> getAddress() {
        return address;
    }

    public void setAddress(List<AddressDto> address) {
        this.address = address;
    }
}
