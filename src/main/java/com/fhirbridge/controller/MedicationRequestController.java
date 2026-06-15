package com.fhirbridge.controller;

import com.fhirbridge.config.OpenApiConfig;
import com.fhirbridge.dto.CreateMedicationRequestRequest;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.MedicationRequestResponse;
import com.fhirbridge.fhir.OperationOutcomeResponse;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.service.MedicationRequestCreateResult;
import com.fhirbridge.service.MedicationRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/fhir/MedicationRequest")
@Tag(name = "MedicationRequest", description = "Clinician-entered simplified medication request APIs.")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class MedicationRequestController {

    private final MedicationRequestService medicationRequestService;

    public MedicationRequestController(MedicationRequestService medicationRequestService) {
        this.medicationRequestService = medicationRequestService;
    }

    @PostMapping
    @Operation(
            summary = "Create a MedicationRequest",
            description = """
                    CLINICIAN-only. Creates a clinician-entered MedicationRequest during an IN_PROGRESS Encounter.
                    Optional Idempotency-Key prevents duplicate creation for retrying external clients.
                    First request returns 201; replay with the same key, user, and resource type returns the existing resource with 200.
                    Request-body mismatch detection is not implemented in this educational version.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "MedicationRequest created",
                    content = @Content(schema = @Schema(implementation = MedicationRequestResponse.class))),
            @ApiResponse(responseCode = "200", description = "Idempotent replay returned existing MedicationRequest",
                    content = @Content(schema = @Schema(implementation = MedicationRequestResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error, invalid Idempotency-Key, or Encounter is not IN_PROGRESS",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "CLINICIAN role, patient access, or practitioner ownership required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Encounter not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "409", description = "Idempotency conflict",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<MedicationRequestResponse> createMedicationRequest(
            @Valid @RequestBody CreateMedicationRequestRequest request,
            @Parameter(
                    name = "Idempotency-Key",
                    in = ParameterIn.HEADER,
                    description = "Optional retry key, up to 128 characters. Same key/user/resource type replays the existing MedicationRequest.",
                    example = "medreq-001"
            )
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        MedicationRequestCreateResult result = medicationRequestService.createMedicationRequest(
                request,
                userDetails,
                idempotencyKey
        );

        HttpStatus status = result.replay() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(result.response());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a MedicationRequest by ID", description = "Returns a MedicationRequest after resource-level authorization.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "MedicationRequest found",
                    content = @Content(schema = @Schema(implementation = MedicationRequestResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "MedicationRequest not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<MedicationRequestResponse> getMedicationRequestById(
            @Parameter(description = "MedicationRequest database ID", example = "70") @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(medicationRequestService.getMedicationRequestById(id, userDetails));
    }

    @GetMapping
    @Operation(summary = "Search MedicationRequests by Patient", description = "Returns a simplified FHIR Bundle for one Patient.")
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
    public ResponseEntity<BundleResponse<MedicationRequestResponse>> listMedicationRequestsByPatient(
            @Parameter(description = "Patient ID filter", example = "10") @RequestParam(required = false, name = "patient") Long patientId,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size. Values above the project maximum are capped.", example = "20") @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(
                medicationRequestService.listMedicationRequestsByPatient(patientId, page, size, userDetails)
        );
    }
}
