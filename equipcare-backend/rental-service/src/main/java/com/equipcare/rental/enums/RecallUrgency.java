package com.equipcare.rental.enums;

/** How urgently a hospital needs its rented device back. CRITICAL and HIGH make the pickup job URGENT. */
public enum RecallUrgency {
    CRITICAL,
    HIGH,
    MEDIUM,
    LOW;

    public boolean isUrgent() {
        return this == CRITICAL || this == HIGH;
    }
}
