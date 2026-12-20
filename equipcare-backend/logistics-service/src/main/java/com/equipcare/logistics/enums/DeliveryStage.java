package com.equipcare.logistics.enums;

/**
 * The 5 steps of one delivery, in order. The stage number shown in React is the position + 1 (not stored).
 * Logistics moves the delivery one step forward at a time up to REACHED_DESTINATION;
 * DELIVERED is reached ONLY by verifying the receiver's OTP.
 */
public enum DeliveryStage {
    PACKED("Packed"),
    SHIPPED("Shipped"),
    IN_TRANSIT("In Transit"),
    REACHED_DESTINATION("Reached Destination"),
    DELIVERED("Delivered");

    /** Text shown in the delivery timeline. */
    private final String label;

    DeliveryStage(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 1 for PACKED ... 5 for DELIVERED. */
    public int getStageNumber() {
        return ordinal() + 1;
    }

    /** The stage after this one, or null for DELIVERED (the last stage). */
    public DeliveryStage next() {
        DeliveryStage[] allStages = values();
        int nextPosition = ordinal() + 1;
        if (nextPosition >= allStages.length) {
            return null;
        }
        return allStages[nextPosition];
    }
}
