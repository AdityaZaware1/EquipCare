package com.equipcare.logistics.enums;

/** Phase 7: what a support ticket is about. */
public enum SupportCategory {
    OTP_ISSUE("OTP Issue"),
    DELAY("Delay"),
    DAMAGE("Damage"),
    ADDRESS_ISSUE("Address Issue"),
    OTHER("Other");

    /** Text shown in React. */
    private final String label;

    SupportCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
