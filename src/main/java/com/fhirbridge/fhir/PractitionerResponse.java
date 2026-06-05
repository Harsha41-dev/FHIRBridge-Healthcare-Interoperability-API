package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Simplified FHIR R4-style Practitioner response.")
public class PractitionerResponse {

    private String resourceType = "Practitioner";
    private String id;
    private List<IdentifierDto> identifier;
    private List<HumanNameDto> name;
    private List<ContactPointDto> telecom;
    private boolean active;
    private List<PractitionerQualificationDto> qualification;

    public PractitionerResponse() {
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

    public List<ContactPointDto> getTelecom() {
        return telecom;
    }

    public void setTelecom(List<ContactPointDto> telecom) {
        this.telecom = telecom;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<PractitionerQualificationDto> getQualification() {
        return qualification;
    }

    public void setQualification(List<PractitionerQualificationDto> qualification) {
        this.qualification = qualification;
    }
}
