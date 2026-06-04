package com.fhirbridge.fhir;

import java.time.LocalDateTime;

public class PeriodDto {

    private LocalDateTime start;
    private LocalDateTime end;

    public PeriodDto() {
    }

    public PeriodDto(LocalDateTime start, LocalDateTime end) {
        this.start = start;
        this.end = end;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public void setEnd(LocalDateTime end) {
        this.end = end;
    }
}
