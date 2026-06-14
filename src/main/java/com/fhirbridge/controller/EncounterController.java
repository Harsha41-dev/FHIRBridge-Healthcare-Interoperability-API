package com.fhirbridge.controller;

import com.fhirbridge.config.OpenApiConfig;
import com.fhirbridge.dto.CreateEncounterRequest;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.EncounterResponse;
import com.fhirbridge.fhir.OperationOutcomeResponse;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.service.EncounterService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/fhir/Encounter")
@Tag(name = "Encounter", description = "Clinical visit workflow APIs.")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class EncounterController {

    private final EncounterService encounterService;

    public EncounterController(EncounterService encounterService) {
        this.encounterService = encounterService;
    }

    @PostMapping
    @Operation(
            summary = "Create an Encounter",
            description = "CLINICIAN-only. Patient and Practitioner are derived from a BOOKED Appointment."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Encounter created",
                    content = @Content(schema = @Schema(implementation = EncounterResponse.class))),
            @ApiResponse(responseCode = "400", description = "Appointment is not BOOKED or request is invalid",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "CLINICIAN role, patient access, or practitioner ownership required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Appointment not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "409", description = "Duplicate Encounter identifier or Appointment",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<EncounterResponse> createEncounter(
            @Valid @RequestBody CreateEncounterRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(encounterService.createEncounter(request, userDetails));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an Encounter by ID", description = "Returns an Encounter after patient-level and clinician-practitioner checks.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Encounter found",
                    content = @Content(schema = @Schema(implementation = EncounterResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Encounter not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<EncounterResponse> getEncounterById(
            @Parameter(description = "Encounter database ID", example = "40") @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(encounterService.getEncounterById(id, userDetails));
    }

    @GetMapping
    @Operation(summary = "Search Encounters by Patient", description = "Returns a simplified FHIR Bundle for one Patient.")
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
    public ResponseEntity<BundleResponse<EncounterResponse>> listEncountersByPatient(
            @Parameter(description = "Patient ID filter", example = "10") @RequestParam(required = false, name = "patient") Long patientId,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size. Values above the project maximum are capped.", example = "20") @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(encounterService.listEncountersByPatient(patientId, page, size, userDetails));
    }

    @PutMapping("/{id}/finish")
    @Operation(
            summary = "Finish an Encounter",
            description = "CLINICIAN-only. Marks the Encounter as FINISHED and the linked Appointment as FULFILLED."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Encounter finished",
                    content = @Content(schema = @Schema(implementation = EncounterResponse.class))),
            @ApiResponse(responseCode = "400", description = "Encounter is not IN_PROGRESS",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "CLINICIAN role, patient access, or practitioner ownership required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Encounter not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<EncounterResponse> finishEncounter(
            @Parameter(description = "Encounter database ID", example = "40") @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(encounterService.finishEncounter(id, userDetails));
    }
}
