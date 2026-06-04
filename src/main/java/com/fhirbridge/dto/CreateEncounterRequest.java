package com.fhirbridge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Request for creating an Encounter from a BOOKED Appointment.")
public class CreateEncounterRequest {

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Unique Encounter identifier.", example = "ENC10025")
    private String identifier;

    @NotNull
    @Schema(description = "BOOKED Appointment ID. Patient and Practitioner are derived from this Appointment.", example = "30")
    private Long appointmentId;

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Simple encounter type.", example = "OUTPATIENT")
    private String encounterType;

    public CreateEncounterRequest() {
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getEncounterType() {
        return encounterType;
    }

    public void setEncounterType(String encounterType) {
        this.encounterType = encounterType;
    }
}
