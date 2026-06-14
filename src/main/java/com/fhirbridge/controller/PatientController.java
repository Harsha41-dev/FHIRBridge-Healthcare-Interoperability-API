package com.fhirbridge.controller;

import com.fhirbridge.config.OpenApiConfig;
import com.fhirbridge.dto.CreatePatientRequest;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.OperationOutcomeResponse;
import com.fhirbridge.fhir.PatientResponse;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/fhir/Patient")
@Tag(name = "Patient", description = "Simplified FHIR R4-style Patient create, read, and search APIs.")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    @Operation(summary = "Create a Patient", description = "ADMIN-only Patient creation using synthetic data.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Patient created",
                    content = @Content(schema = @Schema(implementation = PatientResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "409", description = "Duplicate Patient identifier",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<PatientResponse> createPatient(
            @Valid @RequestBody CreatePatientRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.createPatient(request, userDetails));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a Patient by ID", description = "Returns a Patient only when the current user is authorized for that patient.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient found",
                    content = @Content(schema = @Schema(implementation = PatientResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "Patient access denied",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Patient not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<PatientResponse> getPatientById(
            @Parameter(description = "Patient database ID", example = "10") @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(patientService.getPatientById(id, userDetails));
    }

    @GetMapping
    @Operation(
            summary = "Search Patients",
            description = "Returns a simplified FHIR Bundle. Supports one main search parameter at a time: name, identifier, or birthdate. Non-admin users only see patients granted through patient access."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search completed",
                    content = @Content(schema = @Schema(implementation = BundleResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid search parameter combination or value",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<BundleResponse<PatientResponse>> searchPatients(
            @Parameter(description = "Simple case-insensitive first or last name search", example = "Aarav")
            @RequestParam(required = false) String name,
            @Parameter(description = "Exact Patient identifier search", example = "P10010")
            @RequestParam(required = false) String identifier,
            @Parameter(description = "Exact birth date search. FHIR prefixes such as ge/le are not supported.", example = "2002-05-14")
            @RequestParam(required = false, name = "birthdate")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size. Values above the project maximum are capped.", example = "20") @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(patientService.searchPatients(
                name,
                identifier,
                birthDate,
                page,
                size,
                userDetails
        ));
    }
}
