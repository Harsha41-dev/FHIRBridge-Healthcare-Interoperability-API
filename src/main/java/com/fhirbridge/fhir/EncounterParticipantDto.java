package com.fhirbridge.fhir;

public class EncounterParticipantDto {

    private ReferenceDto individual;

    public EncounterParticipantDto() {
    }

    public EncounterParticipantDto(ReferenceDto individual) {
        this.individual = individual;
    }

    public ReferenceDto getIndividual() {
        return individual;
    }

    public void setIndividual(ReferenceDto individual) {
        this.individual = individual;
    }
}
