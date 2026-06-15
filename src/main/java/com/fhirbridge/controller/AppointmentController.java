package com.fhirbridge.controller;

import com.fhirbridge.config.OpenApiConfig;
import com.fhirbridge.dto.CreateAppointmentRequest;
import com.fhirbridge.fhir.BundleResponse;
import com.fhirbridge.fhir.AppointmentResponse;
import com.fhirbridge.fhir.OperationOutcomeResponse;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.service.AppointmentService;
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
@RequestMapping("/fhir/Appointment")
@Tag(name = "Appointment", description = "Appointment booking APIs with simple conflict protection.")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @Operation(
            summary = "Create an Appointment",
            description = "ADMIN/CLINICIAN-only. Creates a BOOKED appointment. Overlapping active intervals for the same Practitioner are rejected."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Appointment created",
                    content = @Content(schema = @Schema(implementation = AppointmentResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation or business rule error",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "Patient or practitioner access denied",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Patient or Practitioner not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "409", description = "Appointment slot conflict",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<AppointmentResponse> createAppointment(
            @Valid @RequestBody CreateAppointmentRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.createAppointment(request, userDetails));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an Appointment by ID", description = "Returns an Appointment when the user is authorized for the related Patient and Practitioner.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment found",
                    content = @Content(schema = @Schema(implementation = AppointmentResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "404", description = "Appointment not found",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<AppointmentResponse> getAppointmentById(
            @Parameter(description = "Appointment database ID", example = "30") @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(appointmentService.getAppointmentById(id, userDetails));
    }

    @GetMapping
    @Operation(summary = "Search Appointments", description = "Returns a simplified FHIR Bundle filtered by patient, practitioner, or both.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search completed",
                    content = @Content(schema = @Schema(implementation = BundleResponse.class))),
            @ApiResponse(responseCode = "400", description = "Missing or invalid search parameter",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded for INTEGRATION_CLIENT requests",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<BundleResponse<AppointmentResponse>> listAppointments(
            @Parameter(description = "Patient ID filter", example = "10") @RequestParam(required = false, name = "patient") Long patientId,
            @Parameter(description = "Practitioner ID filter", example = "5") @RequestParam(required = false, name = "practitioner") Long practitionerId,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size. Values above the project maximum are capped.", example = "20") @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(appointmentService.searchAppointments(
                patientId,
                practitionerId,
                page,
                size,
                userDetails
        ));
    }
}
