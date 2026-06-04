package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Simplified FHIR R4-style Appointment response.")
public class AppointmentResponse {

    private String resourceType = "Appointment";
    private String id;
    private String status;
    private LocalDateTime start;
    private LocalDateTime end;
    private String description;
    private List<AppointmentParticipantDto> participant;

    public AppointmentResponse() {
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public void setEnd(LocalDateTime end) {
        this.end = end;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<AppointmentParticipantDto> getParticipant() {
        return participant;
    }

    public void setParticipant(List<AppointmentParticipantDto> participant) {
        this.participant = participant;
    }
}
