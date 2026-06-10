package com.pflegeheim.dienstplan.domain.enums;

public enum VacationStatus {
    PENDING("Beantragt"),
    APPROVED("Genehmigt"),
    REJECTED("Abgelehnt");

    private final String label;

    VacationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
