package com.fhirbridge.fhir;

public class CodeTextDto {

    private String text;

    public CodeTextDto() {
    }

    public CodeTextDto(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
