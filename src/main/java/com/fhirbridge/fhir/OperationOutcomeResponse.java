package com.fhirbridge.fhir;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "OperationOutcomeResponse", description = "Simplified FHIR-style error envelope used by FHIRBridge.")
public class OperationOutcomeResponse {

    @Schema(description = "FHIR resource type.", example = "OperationOutcome")
    private String resourceType = "OperationOutcome";

    @Schema(description = "Error issues. FHIRBridge usually returns severity=error.")
    private List<OperationOutcomeIssue> issue;

    public OperationOutcomeResponse() {
    }

    public OperationOutcomeResponse(List<OperationOutcomeIssue> issue) {
        this.issue = issue;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public List<OperationOutcomeIssue> getIssue() {
        return issue;
    }

    public void setIssue(List<OperationOutcomeIssue> issue) {
        this.issue = issue;
    }
}
