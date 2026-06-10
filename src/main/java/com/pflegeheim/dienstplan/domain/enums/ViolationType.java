package com.pflegeheim.dienstplan.domain.enums;

public enum ViolationType {
    INSUFFICIENT_STAFF("Unterbesetzung"),
    REST_TIME_VIOLATION("Ruhezeit unterschritten"),
    CONSECUTIVE_DAYS_VIOLATION("Maximale Arbeitstage überschritten"),
    MAX_SHIFTS_WEEK_VIOLATION("Maximale Wochendienste überschritten"),
    QUALIFICATION_MISSING("Qualifikation nicht erfüllt"),
    EARLY_AFTER_NIGHT("Frühschicht nach Nachtschicht");

    private final String label;

    ViolationType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
