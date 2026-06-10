package com.pflegeheim.dienstplan.domain.enums;

public enum UserRole {
    ADMIN("Administrator"),
    PLANNER("Planer"),
    EMPLOYEE("Mitarbeiter");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
