package com.fhirbridge.fhir;

import java.util.List;

public class PractitionerQualificationDto {

    private CodeTextDto code;
    private List<IdentifierDto> identifier;

    public PractitionerQualificationDto() {
    }

    public PractitionerQualificationDto(CodeTextDto code, List<IdentifierDto> identifier) {
        this.code = code;
        this.identifier = identifier;
    }

    public CodeTextDto getCode() {
        return code;
    }

    public void setCode(CodeTextDto code) {
        this.code = code;
    }

    public List<IdentifierDto> getIdentifier() {
        return identifier;
    }

    public void setIdentifier(List<IdentifierDto> identifier) {
        this.identifier = identifier;
    }
}
