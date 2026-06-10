package com.pflegeheim.dienstplan.domain.enums;

public enum PreferenceType {
    PREFER("Wunsch"),
    AVOID("Vermeiden");

    private final String label;

    PreferenceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
