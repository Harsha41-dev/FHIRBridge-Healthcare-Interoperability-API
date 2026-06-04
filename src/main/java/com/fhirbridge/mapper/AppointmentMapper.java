package com.fhirbridge.mapper;

import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.AppointmentParticipantDto;
import com.fhirbridge.fhir.AppointmentResponse;
import com.fhirbridge.fhir.ReferenceDto;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class AppointmentMapper {

    public AppointmentResponse toFhirResponse(AppointmentEntity appointment) {
        AppointmentResponse response = new AppointmentResponse();
        response.setId(String.valueOf(appointment.getId()));
        response.setStatus(toFhirStatus(appointment.getStatus()));
        response.setStart(appointment.getStartTime());
        response.setEnd(appointment.getEndTime());
        response.setDescription(appointment.getReason());
        response.setParticipant(List.of(
                new AppointmentParticipantDto(patientReference(appointment.getPatient()), "accepted"),
                new AppointmentParticipantDto(practitionerReference(appointment.getPractitioner()), "accepted")
        ));
        return response;
    }

    public String toFhirStatus(AppointmentStatus status) {
        if (status == AppointmentStatus.NO_SHOW) {
            return "noshow";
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
