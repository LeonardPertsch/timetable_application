package com.pflegeheim.dienstplan.domain.enums;

public enum EmploymentType {
    VOLLZEIT("Vollzeit"),
    TEILZEIT("Teilzeit"),
    MINIJOB("Minijob"),
    AUSZUBILDENDER("Auszubildender");

    private final String label;

    EmploymentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
