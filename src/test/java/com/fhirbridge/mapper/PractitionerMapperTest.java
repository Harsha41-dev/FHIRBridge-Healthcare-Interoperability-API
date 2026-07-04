package com.fhirbridge.mapper;

import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.fhir.PractitionerResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PractitionerMapperTest {

    private final PractitionerMapper practitionerMapper = new PractitionerMapper();

    @Test
    void mapsPractitionerEntityToSimplifiedFhirPractitionerResponse() {
        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setId(12L);
        practitioner.setIdentifier("PR1005");
        practitioner.setFirstName("Ananya");
        practitioner.setLastName("Rao");
        practitioner.setSpecialization("Dermatology");
        practitioner.setLicenseNumber("LIC-2026-1005");
        practitioner.setPhone("9000000001");
        practitioner.setEmail("ananya.rao@example.com");
        practitioner.setActive(true);

        PractitionerResponse response = practitionerMapper.toFhirResponse(practitioner);

        assertThat(response.getResourceType()).isEqualTo("Practitioner");
        assertThat(response.getId()).isEqualTo("12");
        assertThat(response.getIdentifier()).hasSize(1);
        assertThat(response.getIdentifier().get(0).getSystem()).isEqualTo(PractitionerMapper.PRACTITIONER_IDENTIFIER_SYSTEM);
        assertThat(response.getIdentifier().get(0).getValue()).isEqualTo("PR1005");
        assertThat(response.getName().get(0).getFamily()).isEqualTo("Rao");
        assertThat(response.getName().get(0).getGiven()).containsExactly("Ananya");
        assertThat(response.getTelecom()).hasSize(2);
        assertThat(response.isActive()).isTrue();
        assertThat(response.getQualification().get(0).getCode().getText()).isEqualTo("Dermatology");
        assertThat(response.getQualification().get(0).getIdentifier().get(0).getValue()).isEqualTo("LIC-2026-1005");
    }
}
