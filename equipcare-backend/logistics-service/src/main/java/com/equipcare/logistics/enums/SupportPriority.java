package com.equipcare.logistics.enums;

/** Phase 7: how urgent a support ticket is. Renters may not choose URGENT. */
public enum SupportPriority {
    URGENT("Urgent"),
    HIGH("High"),
    NORMAL("Normal"),
    LOW("Low");

    /** Text shown in React. */
    private final String label;

    SupportPriority(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
