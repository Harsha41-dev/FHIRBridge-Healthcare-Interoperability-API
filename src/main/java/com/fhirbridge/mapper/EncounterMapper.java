package com.fhirbridge.mapper;

import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.EncounterClassDto;
import com.fhirbridge.fhir.EncounterParticipantDto;
import com.fhirbridge.fhir.EncounterResponse;
import com.fhirbridge.fhir.IdentifierDto;
import com.fhirbridge.fhir.PeriodDto;
import com.fhirbridge.fhir.ReferenceDto;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class EncounterMapper {

    public static final String ENCOUNTER_IDENTIFIER_SYSTEM = "https://fhirbridge.demo/encounter-id";

    public EncounterResponse toFhirResponse(EncounterEntity encounter) {
        EncounterResponse response = new EncounterResponse();
        response.setId(String.valueOf(encounter.getId()));
        response.setIdentifier(List.of(new IdentifierDto(
                ENCOUNTER_IDENTIFIER_SYSTEM,
                encounter.getIdentifier()
        )));
        response.setStatus(toFhirStatus(encounter.getStatus()));
        response.setEncounterClass(new EncounterClassDto(encounter.getEncounterType()));
        response.setSubject(patientReference(encounter.getPatient()));
        response.setParticipant(List.of(new EncounterParticipantDto(
                practitionerReference(encounter.getPractitioner())
        )));
        response.setAppointment(List.of(new ReferenceDto(
                "Appointment/" + encounter.getAppointment().getId(),
                null
        )));
        response.setPeriod(new PeriodDto(encounter.getStartTime(), encounter.getEndTime()));
        return response;
    }

    public String toFhirStatus(EncounterStatus status) {
        if (status == EncounterStatus.IN_PROGRESS) {
            return "in-progress";
        }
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
