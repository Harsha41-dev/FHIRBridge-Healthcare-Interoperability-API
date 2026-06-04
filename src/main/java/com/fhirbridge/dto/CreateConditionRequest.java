package com.fhirbridge.dto;

import com.fhirbridge.entity.ClinicalStatus;
import com.fhirbridge.entity.VerificationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Request for creating a simplified Condition during an IN_PROGRESS Encounter.")
public class CreateConditionRequest {

    @NotNull
    @Schema(description = "IN_PROGRESS Encounter ID.", example = "40")
    private Long encounterId;

    @NotBlank
    @Size(max = 80)
    @Schema(description = "Condition code supplied by the client. Full terminology validation is not implemented.", example = "J06.9")
    private String code;

    @NotBlank
    @Size(max = 160)
    @Schema(description = "Human-readable condition display.", example = "Acute upper respiratory infection")
    private String display;

    @NotNull
    @Schema(description = "Simplified clinical status.", example = "ACTIVE")
    private ClinicalStatus clinicalStatus;

    @NotNull
    @Schema(description = "Simplified verification status.", example = "CONFIRMED")
    private VerificationStatus verificationStatus;

    public CreateConditionRequest() {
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

    public ClinicalStatus getClinicalStatus() {
        return clinicalStatus;
    }

    public void setClinicalStatus(ClinicalStatus clinicalStatus) {
        this.clinicalStatus = clinicalStatus;
    }

    public VerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(VerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
    }
}
