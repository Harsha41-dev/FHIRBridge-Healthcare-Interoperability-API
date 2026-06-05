package com.fhirbridge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Request for a clinician-entered simplified MedicationRequest.")
public class CreateMedicationRequestRequest {

    @NotNull
    @Schema(description = "IN_PROGRESS Encounter ID.", example = "40")
    private Long encounterId;

    @NotBlank
    @Size(max = 160)
    @Schema(description = "Medication text entered by the clinician.", example = "Cetirizine")
    private String medication;

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Dosage text entered by the clinician. Drug safety validation is not implemented.", example = "10 mg")
    private String dosage;

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Frequency text.", example = "Once daily")
    private String frequency;

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Duration text.", example = "5 days")
    private String duration;

    @Size(max = 255)
    @Schema(description = "Optional instructions.", example = "Take after food")
    private String instructions;

    public CreateMedicationRequestRequest() {
    }

    public Long getEncounterId() {
        return encounterId;
    }

    public void setEncounterId(Long encounterId) {
        this.encounterId = encounterId;
    }

    public String getMedication() {
        return medication;
    }

    public void setMedication(String medication) {
        this.medication = medication;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }
}
