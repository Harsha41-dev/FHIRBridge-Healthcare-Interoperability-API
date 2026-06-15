package com.fhirbridge.service;

import com.fhirbridge.fhir.MedicationRequestResponse;

public record MedicationRequestCreateResult(
        MedicationRequestResponse response,
        boolean replay
) {
}
