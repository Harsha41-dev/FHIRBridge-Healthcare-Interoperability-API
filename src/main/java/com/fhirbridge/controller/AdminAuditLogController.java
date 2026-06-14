package com.fhirbridge.controller;

import com.fhirbridge.config.OpenApiConfig;
import com.fhirbridge.dto.AuditLogPageResponse;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.fhir.OperationOutcomeResponse;
import com.fhirbridge.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audit-logs")
@Tag(name = "Admin Audit Logs", description = "ADMIN-only metadata audit log retrieval.")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AdminAuditLogController {

    private final AuditService auditService;

    public AdminAuditLogController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @Operation(
            summary = "List audit logs",
            description = "ADMIN-only endpoint returning metadata audit records. This is not a FHIR resource endpoint and does not include clinical payloads."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Audit logs returned",
                    content = @Content(schema = @Schema(implementation = AuditLogPageResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid action filter or pagination value",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(schema = @Schema(implementation = OperationOutcomeResponse.class)))
    })
    public ResponseEntity<AuditLogPageResponse> listAuditLogs(
            @Parameter(description = "Optional audit action filter", example = "PATIENT_READ")
            @RequestParam(required = false) AuditAction action,
            @Parameter(description = "Optional resource type filter", example = "Patient")
            @RequestParam(required = false) String resourceType,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size. Values above the project maximum are capped.", example = "20") @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(auditService.searchAuditLogs(action, resourceType, page, size));
    }
}
