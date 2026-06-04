package com.fhirbridge.mapper;

import com.fhirbridge.entity.ClinicalStatus;
import com.fhirbridge.entity.ConditionEntity;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.VerificationStatus;
import com.fhirbridge.fhir.CodeableConceptDto;
import com.fhirbridge.fhir.CodingDto;
import com.fhirbridge.fhir.ConditionResponse;
import com.fhirbridge.fhir.ReferenceDto;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class ConditionMapper {

    public ConditionResponse toFhirResponse(ConditionEntity condition) {
        ConditionResponse response = new ConditionResponse();
        response.setId(String.valueOf(condition.getId()));
        response.setClinicalStatus(statusConcept(toFhirStatus(condition.getClinicalStatus())));
        response.setVerificationStatus(statusConcept(toFhirStatus(condition.getVerificationStatus())));
        response.setCode(new CodeableConceptDto(
                List.of(new CodingDto(condition.getCode(), condition.getDisplay())),
                condition.getDisplay()
        ));
        response.setSubject(patientReference(condition.getPatient()));
        response.setEncounter(new ReferenceDto("Encounter/" + condition.getEncounter().getId(), null));
        response.setAsserter(practitionerReference(condition.getPractitioner()));
        response.setRecordedDate(condition.getRecordedDate());
        return response;
    }

    public String toFhirStatus(ClinicalStatus status) {
        return status.name().toLowerCase(Locale.ROOT);
    }

    public String toFhirStatus(VerificationStatus status) {
        return status.name().toLowerCase(Locale.ROOT);
    }

    private CodeableConceptDto statusConcept(String status) {
        return new CodeableConceptDto(List.of(new CodingDto(status, status)), status);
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
