package com.fhirbridge.exception;

import com.fhirbridge.fhir.OperationOutcomeFactory;
import com.fhirbridge.fhir.OperationOutcomeIssue;
import com.fhirbridge.fhir.OperationOutcomeResponse;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Comparator;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<OperationOutcomeResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<OperationOutcomeIssue> fieldIssues = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .sorted(Comparator.comparing(FieldError::getField))
                .map(fieldError -> OperationOutcomeFactory.errorIssue(
                        "invalid",
                        safeDiagnostics(fieldError.getDefaultMessage(), "Invalid field value"),
                        List.of(fieldError.getField())
                ))
                .toList();

        if (!fieldIssues.isEmpty()) {
            return build(HttpStatus.BAD_REQUEST, OperationOutcomeFactory.issues(fieldIssues));
        }

        List<OperationOutcomeIssue> globalIssues = ex.getBindingResult()
                .getGlobalErrors()
                .stream()
                .map(this::toGlobalValidationIssue)
                .toList();

        if (!globalIssues.isEmpty()) {
            return build(HttpStatus.BAD_REQUEST, OperationOutcomeFactory.issues(globalIssues));
        }

        return singleIssue(HttpStatus.BAD_REQUEST, "invalid", "Validation failed");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<OperationOutcomeResponse> handleMalformedRequest() {
        return singleIssue(HttpStatus.BAD_REQUEST, "invalid", "Malformed or invalid request body");
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            ConstraintViolationException.class
    })
    public ResponseEntity<OperationOutcomeResponse> handleInvalidQueryParameter(Exception ex) {
        if (ex instanceof MethodArgumentTypeMismatchException mismatchException) {
            return singleIssue(
                    HttpStatus.BAD_REQUEST,
                    "invalid",
                    "Invalid value for parameter: " + mismatchException.getName()
            );
        }

        if (ex instanceof MissingServletRequestParameterException missingParameterException) {
            return singleIssue(
                    HttpStatus.BAD_REQUEST,
                    "invalid",
                    "Missing required parameter: " + missingParameterException.getParameterName()
            );
        }

        return singleIssue(HttpStatus.BAD_REQUEST, "invalid", "Invalid request parameter");
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<OperationOutcomeResponse> handleBadRequest(BadRequestException ex) {
        return singleIssue(HttpStatus.BAD_REQUEST, "invalid", ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<OperationOutcomeResponse> handleConflict(ConflictException ex) {
        return singleIssue(HttpStatus.CONFLICT, "conflict", ex.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<OperationOutcomeResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        return singleIssue(HttpStatus.NOT_FOUND, "not-found", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<OperationOutcomeResponse> handleAccessDenied() {
        return singleIssue(HttpStatus.FORBIDDEN, "forbidden", "Access denied");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<OperationOutcomeResponse> handleDataIntegrityViolation() {
        return singleIssue(HttpStatus.CONFLICT, "conflict", "Request conflicts with existing data");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<OperationOutcomeResponse> handleAuthentication() {
        return singleIssue(HttpStatus.UNAUTHORIZED, "login", "Invalid email or password");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<OperationOutcomeResponse> handleUnexpected(Exception ex) {
        log.error("Unexpected API exception: {}", ex.getMessage(), ex);
        return singleIssue(HttpStatus.INTERNAL_SERVER_ERROR, "exception", "An unexpected server error occurred");
    }

    private OperationOutcomeIssue toGlobalValidationIssue(ObjectError objectError) {
        return OperationOutcomeFactory.errorIssue(
                "invalid",
                safeDiagnostics(objectError.getDefaultMessage(), "Validation failed"),
                List.of()
        );
    }

    private ResponseEntity<OperationOutcomeResponse> singleIssue(
            HttpStatus status,
            String code,
            String diagnostics
    ) {
        return build(status, OperationOutcomeFactory.singleIssue(code, diagnostics));
    }

    private ResponseEntity<OperationOutcomeResponse> build(
            HttpStatus status,
            OperationOutcomeResponse operationOutcome
    ) {
        return ResponseEntity.status(status).body(operationOutcome);
    }

    private String safeDiagnostics(String diagnostics, String fallback) {
        if (diagnostics == null || diagnostics.isBlank()) {
            return fallback;
        }
        return diagnostics;
    }
}
