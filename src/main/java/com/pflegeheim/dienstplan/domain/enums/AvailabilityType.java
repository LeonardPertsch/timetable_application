package com.pflegeheim.dienstplan.domain.enums;

public enum AvailabilityType {
    AVAILABLE("Verfügbar"),
    UNAVAILABLE("Nicht verfügbar"),
    PREFERRED_OFF("Wunschfrei"),
    PREFERRED_WORK("Wunschdienst");

    private final String label;

    AvailabilityType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
