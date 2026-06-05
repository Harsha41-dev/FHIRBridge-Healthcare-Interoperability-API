package com.fhirbridge.fhir;

import java.math.BigDecimal;

public class QuantityDto {

    private BigDecimal value;
    private String unit;

    public QuantityDto() {
    }

    public QuantityDto(BigDecimal value, String unit) {
        this.value = value;
        this.unit = unit;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }
}
