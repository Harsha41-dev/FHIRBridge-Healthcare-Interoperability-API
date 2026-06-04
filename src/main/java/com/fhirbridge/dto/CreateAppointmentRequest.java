package com.fhirbridge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Schema(description = "Request for booking an Appointment.")
public class CreateAppointmentRequest {

    @NotNull
    @Schema(description = "Patient ID.", example = "10")
    private Long patientId;

    @NotNull
    @Schema(description = "Practitioner ID.", example = "5")
    private Long practitionerId;

    @NotNull
    @Future
    @Schema(description = "Appointment start time. Must be in the future.", example = "2026-09-01T10:00:00")
    private LocalDateTime start;

    @NotNull
    @Schema(description = "Appointment end time. Must be after start.", example = "2026-09-01T10:30:00")
    private LocalDateTime end;

    @Size(max = 500)
    @Schema(description = "Appointment reason.", example = "Dermatology consultation")
    private String reason;

    public CreateAppointmentRequest() {
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public Long getPractitionerId() {
        return practitionerId;
    }

    public void setPractitionerId(Long practitionerId) {
        this.practitionerId = practitionerId;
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

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
