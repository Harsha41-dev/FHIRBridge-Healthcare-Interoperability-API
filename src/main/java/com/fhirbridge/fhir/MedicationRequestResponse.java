package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Simplified FHIR R4-style MedicationRequest response for clinician-entered medication orders.")
public class MedicationRequestResponse {

    private String resourceType = "MedicationRequest";
    private String id;
    private String status;
    private String intent = "order";
    private CodeableConceptDto medicationCodeableConcept;
    private ReferenceDto subject;
    private ReferenceDto encounter;
    private ReferenceDto requester;
    private LocalDateTime authoredOn;
    private List<DosageInstructionDto> dosageInstruction;

    public MedicationRequestResponse() {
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

    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public CodeableConceptDto getMedicationCodeableConcept() {
        return medicationCodeableConcept;
    }

    public void setMedicationCodeableConcept(CodeableConceptDto medicationCodeableConcept) {
        this.medicationCodeableConcept = medicationCodeableConcept;
    }

    public ReferenceDto getSubject() {
        return subject;
    }

    public void setSubject(ReferenceDto subject) {
        this.subject = subject;
    }

    public ReferenceDto getEncounter() {
        return encounter;
    }

    public void setEncounter(ReferenceDto encounter) {
        this.encounter = encounter;
    }

    public ReferenceDto getRequester() {
        return requester;
    }

    public void setRequester(ReferenceDto requester) {
        this.requester = requester;
    }

    public LocalDateTime getAuthoredOn() {
        return authoredOn;
    }

    public void setAuthoredOn(LocalDateTime authoredOn) {
        this.authoredOn = authoredOn;
    }

    public List<DosageInstructionDto> getDosageInstruction() {
        return dosageInstruction;
    }

    public void setDosageInstruction(List<DosageInstructionDto> dosageInstruction) {
        this.dosageInstruction = dosageInstruction;
    }
}
