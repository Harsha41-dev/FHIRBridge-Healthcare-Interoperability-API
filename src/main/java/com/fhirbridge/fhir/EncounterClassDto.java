package com.fhirbridge.fhir;

public class EncounterClassDto {

    private String display;

    public EncounterClassDto() {
    }

    public EncounterClassDto(String display) {
        this.display = display;
    }

    public String getDisplay() {
        return display;
    }

    public void setDisplay(String display) {
        this.display = display;
    }
}
