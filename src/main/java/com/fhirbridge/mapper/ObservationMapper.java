package com.fhirbridge.mapper;

import com.fhirbridge.entity.ObservationEntity;
import com.fhirbridge.entity.ObservationStatus;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.CodeableConceptDto;
import com.fhirbridge.fhir.CodingDto;
import com.fhirbridge.fhir.ObservationResponse;
import com.fhirbridge.fhir.QuantityDto;
import com.fhirbridge.fhir.ReferenceDto;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class ObservationMapper {

    public ObservationResponse toFhirResponse(ObservationEntity observation) {
        ObservationResponse response = new ObservationResponse();
        response.setId(String.valueOf(observation.getId()));
        response.setStatus(toFhirStatus(observation.getStatus()));
        response.setCode(new CodeableConceptDto(
                List.of(new CodingDto(observation.getCode(), observation.getDisplay())),
                observation.getDisplay()
        ));
        response.setSubject(patientReference(observation.getPatient()));
        response.setEncounter(new ReferenceDto("Encounter/" + observation.getEncounter().getId(), null));
        response.setPerformer(List.of(practitionerReference(observation.getPractitioner())));
        response.setEffectiveDateTime(observation.getEffectiveDateTime());
        response.setValueQuantity(new QuantityDto(observation.getValue(), observation.getUnit()));
        return response;
    }

    public String toFhirStatus(ObservationStatus status) {
        return status.name().toLowerCase(Locale.ROOT);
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
