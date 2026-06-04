package com.fhirbridge.fhir;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(
        name = "BundleResponse",
        description = "Simplified educational FHIR-style Bundle used for search results. It does not implement full FHIR Bundle semantics."
)
public class BundleResponse<T> {

    @Schema(description = "FHIR resource type.", example = "Bundle")
    private String resourceType = "Bundle";

    @Schema(description = "Bundle type for search responses.", example = "searchset")
    private String type = "searchset";

    @Schema(description = "Total authorized matching results.", example = "2")
    private long total;

    @Schema(description = "Current zero-based page.", example = "0")
    private int page;

    @Schema(description = "Page size.", example = "20")
    private int size;

    @Schema(description = "Total pages.", example = "1")
    private int totalPages;

    @Schema(description = "Search result entries. Each entry contains one resource.")
    private List<BundleEntry<T>> entry;

    public BundleResponse() {
    }

    public BundleResponse(
            long total,
            int page,
            int size,
            int totalPages,
            List<BundleEntry<T>> entry
    ) {
        this.total = total;
        this.page = page;
        this.size = size;
        this.totalPages = totalPages;
        this.entry = entry;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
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

    public List<BundleEntry<T>> getEntry() {
        return entry;
    }

    public void setEntry(List<BundleEntry<T>> entry) {
        this.entry = entry;
    }
}
