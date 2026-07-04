package com.fhirbridge.mapper;

import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.ObservationEntity;
import com.fhirbridge.entity.ObservationStatus;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.ObservationResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ObservationMapperTest {

    private final ObservationMapper observationMapper = new ObservationMapper();

    @Test
    void mapsObservationEntityToSimplifiedFhirObservationResponse() {
        ObservationEntity observation = observation();

        ObservationResponse response = observationMapper.toFhirResponse(observation);

        assertThat(response.getResourceType()).isEqualTo("Observation");
        assertThat(response.getId()).isEqualTo("55");
        assertThat(response.getStatus()).isEqualTo("final");
        assertThat(response.getCode().getCoding().get(0).getCode()).isEqualTo("body-temperature");
        assertThat(response.getCode().getText()).isEqualTo("Body Temperature");
        assertThat(response.getSubject().getReference()).isEqualTo("Patient/10");
        assertThat(response.getEncounter().getReference()).isEqualTo("Encounter/40");
        assertThat(response.getPerformer().get(0).getReference()).isEqualTo("Practitioner/5");
        assertThat(response.getEffectiveDateTime()).isEqualTo(LocalDateTime.of(2026, 9, 10, 10, 15));
        assertThat(response.getValueQuantity().getValue()).isEqualByComparingTo("37.2");
        assertThat(response.getValueQuantity().getUnit()).isEqualTo("C");
    }

    private ObservationEntity observation() {
        ObservationEntity observation = new ObservationEntity();
        observation.setId(55L);
        observation.setPatient(patient());
        observation.setEncounter(encounter());
        observation.setPractitioner(practitioner());
        observation.setCode("body-temperature");
        observation.setDisplay("Body Temperature");
        observation.setValue(new BigDecimal("37.2"));
        observation.setUnit("C");
        observation.setStatus(ObservationStatus.FINAL);
        observation.setEffectiveDateTime(LocalDateTime.of(2026, 9, 10, 10, 15));
        return observation;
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

    private EncounterEntity encounter() {
        EncounterEntity encounter = new EncounterEntity();
        encounter.setId(40L);
        encounter.setAppointment(appointment());
        return encounter;
    }

    private AppointmentEntity appointment() {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setId(25L);
        return appointment;
    }
}
