package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Simplified FHIR R4-style Observation response.")
public class ObservationResponse {

    private String resourceType = "Observation";
    private String id;
    private String status;
    private CodeableConceptDto code;
    private ReferenceDto subject;
    private ReferenceDto encounter;
    private List<ReferenceDto> performer;
    private LocalDateTime effectiveDateTime;
    private QuantityDto valueQuantity;

    public ObservationResponse() {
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

    public List<ReferenceDto> getPerformer() {
        return performer;
    }

    public void setPerformer(List<ReferenceDto> performer) {
        this.performer = performer;
    }

    public LocalDateTime getEffectiveDateTime() {
        return effectiveDateTime;
    }

    public void setEffectiveDateTime(LocalDateTime effectiveDateTime) {
        this.effectiveDateTime = effectiveDateTime;
    }

    public QuantityDto getValueQuantity() {
        return valueQuantity;
    }

    public void setValueQuantity(QuantityDto valueQuantity) {
        this.valueQuantity = valueQuantity;
    }
}
