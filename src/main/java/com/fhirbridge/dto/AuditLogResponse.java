package com.fhirbridge.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Metadata-only audit log record. Does not include clinical payloads, JWTs, request bodies, or response bodies.")
public class AuditLogResponse {

    @Schema(description = "Audit log ID.", example = "1")
    private Long id;

    @Schema(description = "Actor user ID.", example = "2")
    private Long userId;

    @Schema(description = "Actor email captured at the time of the action.", example = "clinician1@fhirbridge.demo")
    private String actorEmail;

    @Schema(description = "Actor role captured at the time of the action.", example = "CLINICIAN")
    private String actorRole;

    @Schema(description = "Action that occurred.", example = "PATIENT_READ")
    private String action;

    @Schema(description = "Resource type involved in the action.", example = "Patient")
    private String resourceType;

    @Schema(description = "Resource ID involved in the action.", example = "10")
    private Long resourceId;

    @Schema(description = "Audit timestamp.", example = "2026-08-27T10:15:30")
    private LocalDateTime createdAt;

    public AuditLogResponse() {
    }

    public AuditLogResponse(
            Long id,
            Long userId,
            String actorEmail,
            String actorRole,
            String action,
            String resourceType,
            Long resourceId,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.actorEmail = actorEmail;
        this.actorRole = actorRole;
        this.action = action;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getActorEmail() {
        return actorEmail;
    }

    public void setActorEmail(String actorEmail) {
        this.actorEmail = actorEmail;
    }

    public String getActorRole() {
        return actorRole;
    }

    public void setActorRole(String actorRole) {
        this.actorRole = actorRole;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public Long getResourceId() {
        return resourceId;
    }

    public void setResourceId(Long resourceId) {
        this.resourceId = resourceId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
