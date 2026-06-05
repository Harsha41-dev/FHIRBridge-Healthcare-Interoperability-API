package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(name = "OperationOutcomeIssue", description = "Simplified OperationOutcome issue.")
public class OperationOutcomeIssue {

    @Schema(description = "Issue severity.", example = "error")
    private String severity;

    @Schema(
            description = "Simplified FHIR-style issue code.",
            example = "not-found",
            allowableValues = {"invalid", "login", "forbidden", "not-found", "conflict", "throttled", "exception"}
    )
    private String code;

    @Schema(description = "Safe human-readable diagnostic message.", example = "Patient not found")
    private String diagnostics;

    @Schema(description = "Optional field expressions for validation errors.", example = "[\"identifier\"]")
    private List<String> expression;

    public OperationOutcomeIssue() {
    }

    public OperationOutcomeIssue(String severity, String code, String diagnostics, List<String> expression) {
        this.severity = severity;
        this.code = code;
        this.diagnostics = diagnostics;
        this.expression = expression;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDiagnostics() {
        return diagnostics;
    }

    public void setDiagnostics(String diagnostics) {
        this.diagnostics = diagnostics;
    }

    public List<String> getExpression() {
        return expression;
    }

    public void setExpression(List<String> expression) {
        this.expression = expression;
    }
}
