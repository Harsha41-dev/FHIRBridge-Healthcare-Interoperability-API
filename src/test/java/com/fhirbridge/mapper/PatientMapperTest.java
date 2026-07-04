package com.fhirbridge.mapper;

import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.fhir.PatientResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PatientMapperTest {

    private final PatientMapper patientMapper = new PatientMapper();

    @Test
    void mapsPatientEntityToSimplifiedFhirPatientResponse() {
        PatientEntity patient = new PatientEntity();
        patient.setId(10L);
        patient.setIdentifier("P10010");
        patient.setFirstName("Aarav");
        patient.setLastName("Sharma");
        patient.setGender(Gender.MALE);
        patient.setBirthDate(LocalDate.of(2002, 5, 14));
        patient.setPhone("9000000000");
        patient.setEmail("aarav@example.com");
        patient.setAddress("Hyderabad");

        PatientResponse response = patientMapper.toFhirResponse(patient);

        assertThat(response.getResourceType()).isEqualTo("Patient");
        assertThat(response.getId()).isEqualTo("10");
        assertThat(response.getIdentifier()).hasSize(1);
        assertThat(response.getIdentifier().get(0).getSystem()).isEqualTo(PatientMapper.PATIENT_IDENTIFIER_SYSTEM);
        assertThat(response.getIdentifier().get(0).getValue()).isEqualTo("P10010");
        assertThat(response.getName().get(0).getFamily()).isEqualTo("Sharma");
        assertThat(response.getName().get(0).getGiven()).containsExactly("Aarav");
        assertThat(response.getGender()).isEqualTo("male");
        assertThat(response.getBirthDate()).isEqualTo(LocalDate.of(2002, 5, 14));
        assertThat(response.getTelecom()).hasSize(2);
        assertThat(response.getAddress().get(0).getText()).isEqualTo("Hyderabad");
    }
}
