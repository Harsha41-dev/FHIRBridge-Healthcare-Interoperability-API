package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Simplified FHIR R4-style Condition response.")
public class ConditionResponse {

    private String resourceType = "Condition";
    private String id;
    private CodeableConceptDto clinicalStatus;
    private CodeableConceptDto verificationStatus;
    private CodeableConceptDto code;
    private ReferenceDto subject;
    private ReferenceDto encounter;
    private ReferenceDto asserter;
    private LocalDateTime recordedDate;

    public ConditionResponse() {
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

    public CodeableConceptDto getClinicalStatus() {
        return clinicalStatus;
    }

    public void setClinicalStatus(CodeableConceptDto clinicalStatus) {
        this.clinicalStatus = clinicalStatus;
    }

    public CodeableConceptDto getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(CodeableConceptDto verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public CodeableConceptDto getCode() {
        return code;
    }

    public void setCode(CodeableConceptDto code) {
        this.code = code;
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

    public ReferenceDto getAsserter() {
        return asserter;
    }

    public void setAsserter(ReferenceDto asserter) {
        this.asserter = asserter;
    }

    public LocalDateTime getRecordedDate() {
        return recordedDate;
    }

    public void setRecordedDate(LocalDateTime recordedDate) {
        this.recordedDate = recordedDate;
    }
}
