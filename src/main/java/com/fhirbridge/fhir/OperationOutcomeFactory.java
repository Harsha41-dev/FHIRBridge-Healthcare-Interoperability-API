package com.fhirbridge.fhir;

import java.util.List;

public final class OperationOutcomeFactory {

    private static final String ERROR_SEVERITY = "error";

    private OperationOutcomeFactory() {
    }

    public static OperationOutcomeResponse singleIssue(String code, String diagnostics) {
        return new OperationOutcomeResponse(List.of(new OperationOutcomeIssue(
                ERROR_SEVERITY,
                code,
                diagnostics,
                List.of()
        )));
    }

    public static OperationOutcomeResponse issue(String code, String diagnostics, String expression) {
        return new OperationOutcomeResponse(List.of(new OperationOutcomeIssue(
                ERROR_SEVERITY,
                code,
                diagnostics,
                List.of(expression)
        )));
    }

    public static OperationOutcomeResponse issues(List<OperationOutcomeIssue> issues) {
        return new OperationOutcomeResponse(issues);
    }

    public static OperationOutcomeIssue errorIssue(String code, String diagnostics, List<String> expression) {
        return new OperationOutcomeIssue(ERROR_SEVERITY, code, diagnostics, expression);
    }
}
