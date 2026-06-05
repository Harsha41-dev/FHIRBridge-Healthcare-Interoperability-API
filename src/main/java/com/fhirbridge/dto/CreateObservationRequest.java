package com.fhirbridge.dto;

import com.fhirbridge.entity.ObservationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Request for creating a simplified Observation during an IN_PROGRESS Encounter.")
public class CreateObservationRequest {

    @NotNull
    @Schema(description = "IN_PROGRESS Encounter ID.", example = "40")
    private Long encounterId;

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Observation code supplied by the client. Full terminology validation is not implemented.", example = "8310-5")
    private String code;

    @NotBlank
    @Size(max = 160)
    @Schema(description = "Human-readable observation display.", example = "Body temperature")
    private String display;

    @NotNull
    @Schema(description = "Numeric observation value.", example = "37.2")
    private BigDecimal value;

    @NotBlank
    @Size(max = 40)
    @Schema(description = "Observation unit.", example = "C")
    private String unit;

    @NotNull
    @Schema(description = "Observation status.", example = "FINAL")
    private ObservationStatus status;

    public CreateObservationRequest() {
    }

    public Long getEncounterId() {
        return encounterId;
    }

    public void setEncounterId(Long encounterId) {
        this.encounterId = encounterId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDisplay() {
        return display;
    }

    public void setDisplay(String display) {
        this.display = display;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public ObservationStatus getStatus() {
        return status;
    }

    public void setStatus(ObservationStatus status) {
        this.status = status;
    }
}
