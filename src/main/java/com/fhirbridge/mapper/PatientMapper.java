package com.fhirbridge.mapper;

import com.fhirbridge.dto.CreatePatientRequest;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.fhir.AddressDto;
import com.fhirbridge.fhir.ContactPointDto;
import com.fhirbridge.fhir.HumanNameDto;
import com.fhirbridge.fhir.IdentifierDto;
import com.fhirbridge.fhir.PatientResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class PatientMapper {

    public static final String PATIENT_IDENTIFIER_SYSTEM = "https://fhirbridge.demo/patient-id";

    public PatientEntity toEntity(CreatePatientRequest request) {
        PatientEntity patient = new PatientEntity();
        patient.setIdentifier(request.getIdentifier().trim());
        patient.setFirstName(request.getFirstName().trim());
        patient.setLastName(request.getLastName().trim());
        patient.setGender(request.getGender());
        patient.setBirthDate(request.getBirthDate());
        patient.setPhone(trimToNull(request.getPhone()));
        patient.setEmail(trimToNull(request.getEmail()));
        patient.setAddress(trimToNull(request.getAddress()));
        return patient;
    }

    public PatientResponse toFhirResponse(PatientEntity patient) {
        PatientResponse response = new PatientResponse();
        response.setId(String.valueOf(patient.getId()));
        response.setIdentifier(List.of(new IdentifierDto(PATIENT_IDENTIFIER_SYSTEM, patient.getIdentifier())));
        response.setName(List.of(new HumanNameDto(patient.getLastName(), List.of(patient.getFirstName()))));
        response.setGender(patient.getGender().name().toLowerCase(Locale.ROOT));
        response.setBirthDate(patient.getBirthDate());
        response.setTelecom(toTelecom(patient));
        response.setAddress(toAddress(patient));
        return response;
    }

    private List<ContactPointDto> toTelecom(PatientEntity patient) {
        List<ContactPointDto> telecom = new ArrayList<>();
        if (StringUtils.hasText(patient.getPhone())) {
            telecom.add(new ContactPointDto("phone", patient.getPhone()));
        }
        if (StringUtils.hasText(patient.getEmail())) {
            telecom.add(new ContactPointDto("email", patient.getEmail()));
        }
        return telecom;
    }

    private List<AddressDto> toAddress(PatientEntity patient) {
        if (!StringUtils.hasText(patient.getAddress())) {
            return List.of();
        }
        return List.of(new AddressDto(patient.getAddress()));
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
