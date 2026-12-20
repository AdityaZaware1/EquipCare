package com.equipcare.logistics.enums;

/** Phase 7: who raised a support ticket (SYSTEM = the overdue-delivery job). */
public enum SupportSource {
    LOGISTICS("Logistics"),
    RENTER("Renter"),
    SYSTEM("System");

    /** Text shown in React. */
    private final String label;

    SupportSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
