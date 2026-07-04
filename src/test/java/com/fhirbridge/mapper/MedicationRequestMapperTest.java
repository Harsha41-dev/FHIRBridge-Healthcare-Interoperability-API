package com.fhirbridge.mapper;

import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.MedicationRequestEntity;
import com.fhirbridge.entity.MedicationRequestStatus;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.MedicationRequestResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class MedicationRequestMapperTest {

    private final MedicationRequestMapper medicationRequestMapper = new MedicationRequestMapper();

    @Test
    void mapsMedicationRequestEntityToSimplifiedFhirMedicationRequestResponse() {
        MedicationRequestEntity medicationRequest = medicationRequest();

        MedicationRequestResponse response = medicationRequestMapper.toFhirResponse(medicationRequest);

        assertThat(response.getResourceType()).isEqualTo("MedicationRequest");
        assertThat(response.getId()).isEqualTo("70");
        assertThat(response.getStatus()).isEqualTo("active");
        assertThat(response.getIntent()).isEqualTo("order");
        assertThat(response.getMedicationCodeableConcept().getText()).isEqualTo("Cetirizine");
        assertThat(response.getSubject().getReference()).isEqualTo("Patient/10");
        assertThat(response.getEncounter().getReference()).isEqualTo("Encounter/40");
        assertThat(response.getRequester().getReference()).isEqualTo("Practitioner/5");
        assertThat(response.getAuthoredOn()).isEqualTo(LocalDateTime.of(2026, 9, 10, 10, 20));
        assertThat(response.getDosageInstruction().get(0).getText())
                .isEqualTo("10 mg, Once daily, for 5 days. Take after food");
        assertThat(response.getDosageInstruction().get(0).getDosage()).isEqualTo("10 mg");
        assertThat(response.getDosageInstruction().get(0).getFrequency()).isEqualTo("Once daily");
        assertThat(response.getDosageInstruction().get(0).getDuration()).isEqualTo("5 days");
        assertThat(response.getDosageInstruction().get(0).getInstructions()).isEqualTo("Take after food");
    }

    private MedicationRequestEntity medicationRequest() {
        MedicationRequestEntity medicationRequest = new MedicationRequestEntity();
        medicationRequest.setId(70L);
        medicationRequest.setPatient(patient());
        medicationRequest.setEncounter(encounter());
        medicationRequest.setPractitioner(practitioner());
        medicationRequest.setMedication("Cetirizine");
        medicationRequest.setDosage("10 mg");
        medicationRequest.setFrequency("Once daily");
        medicationRequest.setDuration("5 days");
        medicationRequest.setInstructions("Take after food");
        medicationRequest.setStatus(MedicationRequestStatus.ACTIVE);
        medicationRequest.setAuthoredOn(LocalDateTime.of(2026, 9, 10, 10, 20));
        return medicationRequest;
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
