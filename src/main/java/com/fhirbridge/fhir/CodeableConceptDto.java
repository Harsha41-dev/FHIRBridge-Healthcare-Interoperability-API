package com.fhirbridge.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class CodeableConceptDto {

    private List<CodingDto> coding;
    private String text;

    public CodeableConceptDto() {
    }

    public CodeableConceptDto(List<CodingDto> coding, String text) {
        this.coding = coding;
        this.text = text;
    }

    public List<CodingDto> getCoding() {
        return coding;
    }

    public void setCoding(List<CodingDto> coding) {
        this.coding = coding;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
