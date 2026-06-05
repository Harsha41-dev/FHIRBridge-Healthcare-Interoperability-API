package com.fhirbridge.mapper;

import com.fhirbridge.entity.MedicationRequestEntity;
import com.fhirbridge.entity.MedicationRequestStatus;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.CodeableConceptDto;
import com.fhirbridge.fhir.DosageInstructionDto;
import com.fhirbridge.fhir.MedicationRequestResponse;
import com.fhirbridge.fhir.ReferenceDto;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class MedicationRequestMapper {

    public MedicationRequestResponse toFhirResponse(MedicationRequestEntity medicationRequest) {
        MedicationRequestResponse response = new MedicationRequestResponse();
        response.setId(String.valueOf(medicationRequest.getId()));
        response.setStatus(toFhirStatus(medicationRequest.getStatus()));
        response.setMedicationCodeableConcept(new CodeableConceptDto(null, medicationRequest.getMedication()));
        response.setSubject(patientReference(medicationRequest.getPatient()));
        response.setEncounter(new ReferenceDto("Encounter/" + medicationRequest.getEncounter().getId(), null));
        response.setRequester(practitionerReference(medicationRequest.getPractitioner()));
        response.setAuthoredOn(medicationRequest.getAuthoredOn());
        response.setDosageInstruction(List.of(dosageInstruction(medicationRequest)));
        return response;
    }

    public String toFhirStatus(MedicationRequestStatus status) {
        return status.name().toLowerCase(Locale.ROOT);
    }

    private DosageInstructionDto dosageInstruction(MedicationRequestEntity medicationRequest) {
        return new DosageInstructionDto(
                dosageText(medicationRequest),
                medicationRequest.getDosage(),
                medicationRequest.getFrequency(),
                medicationRequest.getDuration(),
                medicationRequest.getInstructions()
        );
    }

    private String dosageText(MedicationRequestEntity medicationRequest) {
        String baseText = medicationRequest.getDosage()
                + ", "
                + medicationRequest.getFrequency()
                + ", for "
                + medicationRequest.getDuration();

        if (medicationRequest.getInstructions() == null || medicationRequest.getInstructions().isBlank()) {
            return baseText;
        }

        return baseText + ". " + medicationRequest.getInstructions();
    }

    private ReferenceDto patientReference(PatientEntity patient) {
        return new ReferenceDto(
                "Patient/" + patient.getId(),
                patient.getFirstName() + " " + patient.getLastName()
        );
    }

    private ReferenceDto practitionerReference(PractitionerEntity practitioner) {
        return new ReferenceDto(
                "Practitioner/" + practitioner.getId(),
                practitioner.getFirstName() + " " + practitioner.getLastName()
        );
    }
}
