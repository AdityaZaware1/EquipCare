package com.equipcare.logistics.enums;

/** Phase 7: life of a support ticket: OPEN -> IN_PROGRESS (taken by a logistics user) -> RESOLVED. */
public enum SupportStatus {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    /** Text shown in React. */
    private final String label;

    SupportStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
