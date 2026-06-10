package com.pflegeheim.dienstplan.domain.enums;

public enum ViolationSeverity {
    ERROR("Fehler"),
    WARNING("Hinweis");

    private final String label;

    ViolationSeverity(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
