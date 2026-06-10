package com.pflegeheim.dienstplan.domain.enums;

public enum QualificationLevel {
    STATIONSLEITUNG("Stationsleitung"),
    PFLEGEFACHKRAFT("Pflegefachkraft"),
    PFLEGEHELFER("Pflegehelfer"),
    AUSZUBILDENDER("Auszubildender");

    private final String label;

    QualificationLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
