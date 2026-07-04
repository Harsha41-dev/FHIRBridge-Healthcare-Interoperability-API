package com.fhirbridge.exception;

import com.fhirbridge.fhir.OperationOutcomeResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler globalExceptionHandler = new GlobalExceptionHandler();

    @Test
    void unexpectedExceptionsReturnGenericOperationOutcome() {
        ResponseEntity<OperationOutcomeResponse> response = globalExceptionHandler.handleUnexpected(
                new RuntimeException("database password leaked")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getResourceType()).isEqualTo("OperationOutcome");
        assertThat(response.getBody().getIssue().get(0).getSeverity()).isEqualTo("error");
        assertThat(response.getBody().getIssue().get(0).getCode()).isEqualTo("exception");
        assertThat(response.getBody().getIssue().get(0).getDiagnostics())
                .isEqualTo("An unexpected server error occurred");
        assertThat(response.getBody().getIssue().get(0).getDiagnostics()).doesNotContain("database password");
    }
}
