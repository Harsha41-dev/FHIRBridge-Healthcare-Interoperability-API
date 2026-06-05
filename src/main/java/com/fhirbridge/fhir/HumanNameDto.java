package com.fhirbridge.fhir;

import java.util.List;

public class HumanNameDto {

    private String family;
    private List<String> given;

    public HumanNameDto() {
    }

    public HumanNameDto(String family, List<String> given) {
        this.family = family;
        this.given = given;
    }

    public String getFamily() {
        return family;
    }

    public void setFamily(String family) {
        this.family = family;
    }

    public List<String> getGiven() {
        return given;
    }

    public void setGiven(List<String> given) {
        this.given = given;
    }
}
