package com.fhirbridge.mapper;

import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.EncounterResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EncounterMapperTest {

    private final EncounterMapper encounterMapper = new EncounterMapper();

    @Test
    void mapsEncounterEntityToSimplifiedFhirEncounterResponse() {
        PatientEntity patient = patient();
        PractitionerEntity practitioner = practitioner();
        AppointmentEntity appointment = appointment(patient, practitioner);

        EncounterEntity encounter = new EncounterEntity();
        encounter.setId(40L);
        encounter.setIdentifier("ENC10025");
        encounter.setPatient(patient);
        encounter.setPractitioner(practitioner);
        encounter.setAppointment(appointment);
        encounter.setStatus(EncounterStatus.IN_PROGRESS);
        encounter.setEncounterType("OUTPATIENT");
        encounter.setStartTime(LocalDateTime.of(2026, 9, 10, 10, 2));

        EncounterResponse response = encounterMapper.toFhirResponse(encounter);

        assertThat(response.getResourceType()).isEqualTo("Encounter");
        assertThat(response.getId()).isEqualTo("40");
        assertThat(response.getIdentifier().get(0).getSystem()).isEqualTo(EncounterMapper.ENCOUNTER_IDENTIFIER_SYSTEM);
        assertThat(response.getIdentifier().get(0).getValue()).isEqualTo("ENC10025");
        assertThat(response.getStatus()).isEqualTo("in-progress");
        assertThat(response.getEncounterClass().getDisplay()).isEqualTo("OUTPATIENT");
        assertThat(response.getSubject().getReference()).isEqualTo("Patient/10");
        assertThat(response.getParticipant().get(0).getIndividual().getReference()).isEqualTo("Practitioner/5");
        assertThat(response.getAppointment().get(0).getReference()).isEqualTo("Appointment/25");
        assertThat(response.getPeriod().getStart()).isEqualTo(LocalDateTime.of(2026, 9, 10, 10, 2));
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

    private AppointmentEntity appointment(PatientEntity patient, PractitionerEntity practitioner) {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setId(25L);
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(LocalDateTime.of(2026, 9, 10, 10, 0));
        appointment.setEndTime(LocalDateTime.of(2026, 9, 10, 10, 30));
        appointment.setStatus(AppointmentStatus.BOOKED);
        return appointment;
    }
}
