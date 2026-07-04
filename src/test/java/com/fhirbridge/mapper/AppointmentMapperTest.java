package com.fhirbridge.mapper;

import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.AppointmentResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AppointmentMapperTest {

    private final AppointmentMapper appointmentMapper = new AppointmentMapper();

    @Test
    void mapsAppointmentEntityToSimplifiedFhirAppointmentResponse() {
        PatientEntity patient = patient();
        PractitionerEntity practitioner = practitioner();
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setId(25L);
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(LocalDateTime.of(2026, 9, 10, 10, 0));
        appointment.setEndTime(LocalDateTime.of(2026, 9, 10, 10, 30));
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointment.setReason("Dermatology consultation");

        AppointmentResponse response = appointmentMapper.toFhirResponse(appointment);

        assertThat(response.getResourceType()).isEqualTo("Appointment");
        assertThat(response.getId()).isEqualTo("25");
        assertThat(response.getStatus()).isEqualTo("booked");
        assertThat(response.getStart()).isEqualTo(LocalDateTime.of(2026, 9, 10, 10, 0));
        assertThat(response.getEnd()).isEqualTo(LocalDateTime.of(2026, 9, 10, 10, 30));
        assertThat(response.getParticipant().get(0).getActor().getReference()).isEqualTo("Patient/10");
        assertThat(response.getParticipant().get(0).getActor().getDisplay()).isEqualTo("Aarav Sharma");
        assertThat(response.getParticipant().get(1).getActor().getReference()).isEqualTo("Practitioner/5");
        assertThat(response.getParticipant().get(1).getActor().getDisplay()).isEqualTo("Ananya Rao");
    }

    @Test
    void mapsNoShowStatusToSimplifiedFhirValue() {
        assertThat(appointmentMapper.toFhirStatus(AppointmentStatus.NO_SHOW)).isEqualTo("noshow");
    }

    private PatientEntity patient() {
        PatientEntity patient = new PatientEntity();
        patient.setId(10L);
        patient.setIdentifier("P10010");
        patient.setFirstName("Aarav");
        patient.setLastName("Sharma");
        patient.setGender(Gender.MALE);
        patient.setBirthDate(LocalDate.of(2002, 5, 14));
        return patient;
    }

    private PractitionerEntity practitioner() {
        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setId(5L);
        practitioner.setIdentifier("PR1005");
        practitioner.setFirstName("Ananya");
        practitioner.setLastName("Rao");
        practitioner.setSpecialization("Dermatology");
        practitioner.setLicenseNumber("LIC-2026-1005");
        practitioner.setActive(true);
        return practitioner;
    }
}
