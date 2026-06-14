package com.fhirbridge.service;

import com.fhirbridge.dto.AuditLogPageResponse;
import com.fhirbridge.dto.AuditLogResponse;
import com.fhirbridge.entity.AuditAction;
import com.fhirbridge.entity.AuditLogEntity;
import com.fhirbridge.repository.AuditLogRepository;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.util.PageableUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(
            CustomUserDetails userDetails,
            AuditAction action,
            String resourceType,
            Long resourceId
    ) {
        if (userDetails == null) {
            throw new AccessDeniedException("Access denied");
        }

        AuditLogEntity auditLog = new AuditLogEntity();
        auditLog.setUser(userDetails.getUser());
        auditLog.setActorEmail(userDetails.getEmail());
        auditLog.setActorRole(userDetails.getRole().name());
        auditLog.setAction(action);
        auditLog.setResourceType(resourceType);
        auditLog.setResourceId(resourceId);
        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public AuditLogPageResponse searchAuditLogs(
            AuditAction action,
            String resourceType,
            int page,
            int size
    ) {
        Pageable pageable = PageableUtil.of(
                page,
                size,
                Sort.by("createdAt").descending().and(Sort.by("id").descending())
        );

        Page<AuditLogEntity> auditLogs = findAuditLogs(action, resourceType, pageable);
        return toPageResponse(auditLogs);
    }

    private Page<AuditLogEntity> findAuditLogs(
            AuditAction action,
            String resourceType,
            Pageable pageable
    ) {
        boolean hasResourceType = StringUtils.hasText(resourceType);

        if (action != null && hasResourceType) {
            return auditLogRepository.findByActionAndResourceTypeIgnoreCase(action, resourceType.trim(), pageable);
        }
        if (action != null) {
            return auditLogRepository.findByAction(action, pageable);
        }
        if (hasResourceType) {
            return auditLogRepository.findByResourceTypeIgnoreCase(resourceType.trim(), pageable);
        }
        return auditLogRepository.findAll(pageable);
    }

    private AuditLogPageResponse toPageResponse(Page<AuditLogEntity> auditLogs) {
        return new AuditLogPageResponse(
                auditLogs.getTotalElements(),
                auditLogs.getNumber(),
                auditLogs.getSize(),
                auditLogs.getTotalPages(),
                auditLogs.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    private AuditLogResponse toResponse(AuditLogEntity auditLog) {
        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getUser().getId(),
                auditLog.getActorEmail(),
                auditLog.getActorRole(),
                auditLog.getAction().name(),
                auditLog.getResourceType(),
                auditLog.getResourceId(),
                auditLog.getCreatedAt()
        );
    }
}
