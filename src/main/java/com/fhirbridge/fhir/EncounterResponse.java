package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Simplified FHIR R4-style Encounter response.")
public class EncounterResponse {

    private String resourceType = "Encounter";
    private String id;
    private List<IdentifierDto> identifier;
    private String status;

    @JsonProperty("class")
    private EncounterClassDto encounterClass;

    private ReferenceDto subject;
    private List<EncounterParticipantDto> participant;
    private List<ReferenceDto> appointment;
    private PeriodDto period;

    public EncounterResponse() {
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public EncounterClassDto getEncounterClass() {
        return encounterClass;
    }

    public void setEncounterClass(EncounterClassDto encounterClass) {
        this.encounterClass = encounterClass;
    }

    public ReferenceDto getSubject() {
        return subject;
    }

    public void setSubject(ReferenceDto subject) {
        this.subject = subject;
    }

    public List<EncounterParticipantDto> getParticipant() {
        return participant;
    }

    public void setParticipant(List<EncounterParticipantDto> participant) {
        this.participant = participant;
    }

    public List<ReferenceDto> getAppointment() {
        return appointment;
    }

    public void setAppointment(List<ReferenceDto> appointment) {
        this.appointment = appointment;
    }

    public PeriodDto getPeriod() {
        return period;
    }

    public void setPeriod(PeriodDto period) {
        this.period = period;
    }
}
