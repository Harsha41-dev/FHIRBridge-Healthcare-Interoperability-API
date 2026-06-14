package com.fhirbridge.controller;

import com.fhirbridge.config.OpenApiConfig;
import com.fhirbridge.dto.CreatePractitionerRequest;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.OperationOutcomeResponse;
import com.fhirbridge.fhir.PractitionerResponse;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.service.PractitionerService;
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
@RequestMapping("/fhir/Practitioner")
@Tag(name = "Practitioner", description = "Simplified FHIR R4-style Practitioner APIs.")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class PractitionerController {

    private final PractitionerService practitionerService;

    public PractitionerController(PractitionerService practitionerService) {
        this.practitionerService = practitionerService;
    }

    @PostMapping
    @Operation(
            summary = "Create a Practitioner",
            description = "ADMIN-only endpoint. A Practitioner is linked to an existing CLINICIAN user."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Practitioner created",
                    content = @Content(schema = @Schema(implementation = PractitionerResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid linked user or validation error",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Linked user not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "409", description = "Duplicate identifier, license, or linked user",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<PractitionerResponse> createPractitioner(
            @Valid @RequestBody CreatePractitionerRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(practitionerService.createPractitioner(request, userDetails));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a Practitioner by ID", description = "Returns an active Practitioner. Inactive visibility is restricted by service rules.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Practitioner found",
                    content = @Content(schema = @Schema(implementation = PractitionerResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Practitioner not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<PractitionerResponse> getPractitionerById(
            @Parameter(description = "Practitioner database ID", example = "5") @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(practitionerService.getPractitionerById(id, userDetails));
    }

    @GetMapping
    @Operation(summary = "Search Practitioners", description = "Returns a simplified FHIR Bundle of active practitioners, optionally filtered by specialization.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search completed",
                    content = @Content(schema = @Schema(implementation = BundleResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<BundleResponse<PractitionerResponse>> listPractitioners(
            @Parameter(description = "Case-insensitive specialization filter", example = "Dermatology")
            @RequestParam(required = false) String specialization,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size. Values above the project maximum are capped.", example = "20") @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(practitionerService.searchPractitioners(specialization, page, size));
    }
}
