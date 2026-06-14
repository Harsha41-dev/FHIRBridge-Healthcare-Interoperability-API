package com.fhirbridge.controller;

import com.fhirbridge.config.OpenApiConfig;
import com.fhirbridge.dto.CreateObservationRequest;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.ObservationResponse;
import com.fhirbridge.fhir.OperationOutcomeResponse;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.service.ObservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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

@RestController
@RequestMapping("/fhir/Observation")
@Tag(name = "Observation", description = "Simplified clinical observation APIs.")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class ObservationController {

    private final ObservationService observationService;

    public ObservationController(ObservationService observationService) {
        this.observationService = observationService;
    }

    @PostMapping
    @Operation(
            summary = "Create an Observation",
            description = "CLINICIAN-only. Observations can be created only during an IN_PROGRESS Encounter. Code/display values are stored as supplied; full terminology validation is not implemented."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Observation created",
                    content = @Content(schema = @Schema(implementation = ObservationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error or Encounter is not IN_PROGRESS",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "CLINICIAN role, patient access, or practitioner ownership required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Encounter not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<ObservationResponse> createObservation(
            @Valid @RequestBody CreateObservationRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(observationService.createObservation(request, userDetails));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an Observation by ID", description = "Returns an Observation after resource-level authorization.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Observation found",
                    content = @Content(schema = @Schema(implementation = ObservationResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Observation not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<ObservationResponse> getObservationById(
            @Parameter(description = "Observation database ID", example = "25") @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(observationService.getObservationById(id, userDetails));
    }

    @GetMapping
    @Operation(summary = "Search Observations by Patient", description = "Returns a simplified FHIR Bundle for one Patient.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search completed",
                    content = @Content(schema = @Schema(implementation = BundleResponse.class))),
            @ApiResponse(responseCode = "400", description = "Missing patient parameter",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<BundleResponse<ObservationResponse>> listObservationsByPatient(
            @Parameter(description = "Patient ID filter", example = "10") @RequestParam(required = false, name = "patient") Long patientId,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size. Values above the project maximum are capped.", example = "20") @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(observationService.listObservationsByPatient(patientId, page, size, userDetails));
    }
}
