package com.fhirbridge.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Paginated admin response for metadata-only audit logs.")
public class AuditLogPageResponse {

    @Schema(description = "Total matching audit records.", example = "25")
    private long total;

    @Schema(description = "Current zero-based page.", example = "0")
    private int page;

    @Schema(description = "Page size.", example = "20")
    private int size;

    @Schema(description = "Total pages.", example = "2")
    private int totalPages;

    @Schema(description = "Audit log records for this page.")
    private List<AuditLogResponse> content;

    public AuditLogPageResponse() {
    }

    public AuditLogPageResponse(
            long total,
            int page,
            int size,
            int totalPages,
            List<AuditLogResponse> content
    ) {
        this.total = total;
        this.page = page;
        this.size = size;
        this.totalPages = totalPages;
        this.content = content;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public List<AuditLogResponse> getContent() {
        return content;
    }

    public void setContent(List<AuditLogResponse> content) {
        this.content = content;
    }
}
