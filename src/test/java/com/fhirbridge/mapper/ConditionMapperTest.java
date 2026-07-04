package com.fhirbridge.mapper;

import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.ClinicalStatus;
import com.fhirbridge.entity.ConditionEntity;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.VerificationStatus;
import com.fhirbridge.fhir.ConditionResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ConditionMapperTest {

    private final ConditionMapper conditionMapper = new ConditionMapper();

    @Test
    void mapsConditionEntityToSimplifiedFhirConditionResponse() {
        ConditionEntity condition = condition();

        ConditionResponse response = conditionMapper.toFhirResponse(condition);

        assertThat(response.getResourceType()).isEqualTo("Condition");
        assertThat(response.getId()).isEqualTo("65");
        assertThat(response.getClinicalStatus().getText()).isEqualTo("active");
        assertThat(response.getVerificationStatus().getText()).isEqualTo("confirmed");
        assertThat(response.getCode().getCoding().get(0).getCode()).isEqualTo("J06.9");
        assertThat(response.getCode().getText()).isEqualTo("Acute upper respiratory infection");
        assertThat(response.getSubject().getReference()).isEqualTo("Patient/10");
        assertThat(response.getEncounter().getReference()).isEqualTo("Encounter/40");
        assertThat(response.getAsserter().getReference()).isEqualTo("Practitioner/5");
        assertThat(response.getRecordedDate()).isEqualTo(LocalDateTime.of(2026, 9, 10, 10, 20));
    }

    private ConditionEntity condition() {
        ConditionEntity condition = new ConditionEntity();
        condition.setId(65L);
        condition.setPatient(patient());
        condition.setEncounter(encounter());
        condition.setPractitioner(practitioner());
        condition.setCode("J06.9");
        condition.setDisplay("Acute upper respiratory infection");
        condition.setClinicalStatus(ClinicalStatus.ACTIVE);
        condition.setVerificationStatus(VerificationStatus.CONFIRMED);
        condition.setRecordedDate(LocalDateTime.of(2026, 9, 10, 10, 20));
        return condition;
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
