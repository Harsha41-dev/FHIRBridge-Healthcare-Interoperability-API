package com.fhirbridge.fhir;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "BundleEntry", description = "Simplified Bundle entry containing only a resource.")
public class BundleEntry<T> {

    @Schema(description = "FHIR-style resource returned by the search.")
    private T resource;

    public BundleEntry() {
    }

    public BundleEntry(T resource) {
        this.resource = resource;
    }

    public T getResource() {
        return resource;
    }

    public void setResource(T resource) {
        this.resource = resource;
    }
}
