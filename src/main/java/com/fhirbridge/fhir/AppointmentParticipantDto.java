package com.fhirbridge.fhir;

public class AppointmentParticipantDto {

    private ReferenceDto actor;
    private String status;

    public AppointmentParticipantDto() {
    }

    public AppointmentParticipantDto(ReferenceDto actor, String status) {
        this.actor = actor;
        this.status = status;
    }

    public ReferenceDto getActor() {
        return actor;
    }

    public void setActor(ReferenceDto actor) {
        this.actor = actor;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
