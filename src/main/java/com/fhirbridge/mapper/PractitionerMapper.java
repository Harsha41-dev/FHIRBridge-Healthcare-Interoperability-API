package com.fhirbridge.mapper;

import com.fhirbridge.dto.CreatePractitionerRequest;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.User;
import com.fhirbridge.fhir.CodeTextDto;
import com.fhirbridge.fhir.ContactPointDto;
import com.fhirbridge.fhir.HumanNameDto;
import com.fhirbridge.fhir.IdentifierDto;
import com.fhirbridge.fhir.PractitionerQualificationDto;
import com.fhirbridge.fhir.PractitionerResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Component
public class PractitionerMapper {

    public static final String PRACTITIONER_IDENTIFIER_SYSTEM = "https://fhirbridge.demo/practitioner-id";

    public PractitionerEntity toEntity(CreatePractitionerRequest request, User user) {
        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setUser(user);
        practitioner.setIdentifier(request.getIdentifier().trim());
        practitioner.setFirstName(request.getFirstName().trim());
        practitioner.setLastName(request.getLastName().trim());
        practitioner.setSpecialization(request.getSpecialization().trim());
        practitioner.setLicenseNumber(request.getLicenseNumber().trim());
        practitioner.setPhone(trimToNull(request.getPhone()));
        practitioner.setEmail(trimToNull(request.getEmail()));
        practitioner.setActive(true);
        return practitioner;
    }

    public PractitionerResponse toFhirResponse(PractitionerEntity practitioner) {
        PractitionerResponse response = new PractitionerResponse();
        response.setId(String.valueOf(practitioner.getId()));
        response.setIdentifier(List.of(new IdentifierDto(
                PRACTITIONER_IDENTIFIER_SYSTEM,
                practitioner.getIdentifier()
        )));
        response.setName(List.of(new HumanNameDto(
                practitioner.getLastName(),
                List.of(practitioner.getFirstName())
        )));
        response.setTelecom(toTelecom(practitioner));
        response.setActive(practitioner.isActive());
        response.setQualification(List.of(new PractitionerQualificationDto(
                new CodeTextDto(practitioner.getSpecialization()),
                List.of(new IdentifierDto(null, practitioner.getLicenseNumber()))
        )));
        return response;
    }

    private List<ContactPointDto> toTelecom(PractitionerEntity practitioner) {
        List<ContactPointDto> telecom = new ArrayList<>();
        if (StringUtils.hasText(practitioner.getPhone())) {
            telecom.add(new ContactPointDto("phone", practitioner.getPhone()));
        }
        if (StringUtils.hasText(practitioner.getEmail())) {
            telecom.add(new ContactPointDto("email", practitioner.getEmail()));
        }
        return telecom;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
