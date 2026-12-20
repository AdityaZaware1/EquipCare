package com.equipcare.logistics.enums;

/** What a logistics job moves: a rental device to the renter, or back to its hospital. */
public enum JobType {
    RENTAL_DELIVERY("Rental Delivery"),
    RETURN_PICKUP("Return Pickup");

    /** Text shown in reports and CSV files (Phase 7). */
    private final String label;

    JobType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
