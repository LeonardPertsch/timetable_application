package com.pflegeheim.dienstplan.domain.enums;

public enum ScheduleStatus {
    DRAFT("Entwurf"),
    PUBLISHED("Veröffentlicht"),
    ARCHIVED("Archiviert");

    private final String label;

    ScheduleStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
