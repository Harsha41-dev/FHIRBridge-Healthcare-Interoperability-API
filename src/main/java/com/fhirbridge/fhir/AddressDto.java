package com.fhirbridge.fhir;

public class AddressDto {

    private String text;

    public AddressDto() {
    }

    public AddressDto(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
