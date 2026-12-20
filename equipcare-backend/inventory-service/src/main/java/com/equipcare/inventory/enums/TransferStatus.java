package com.equipcare.inventory.enums;

import java.util.List;

/**
 * Where a transfer is in its life. The label is the text shown in the timeline on screen.
 * (The prototype's unused ASSIGNED status is dropped.)
 */
public enum TransferStatus {
    PENDING_LOGISTICS("Awaiting Logistics"),
    PICKUP_SCHEDULED("Pickup Scheduled"),
    IN_TRANSIT("In Transit"),
    DELIVERED("Delivered"),
    RECEIVED("Received"),
    CANCELLED("Cancelled"),
    EXCEPTION("Exception");

    /** Not yet on the road: the Inventory Manager may still cancel. */
    public static final List<TransferStatus> BEFORE_DISPATCH_STATUSES = List.of(PENDING_LOGISTICS, PICKUP_SCHEDULED);

    /** Logistics may dispatch from these. */
    public static final List<TransferStatus> DISPATCHABLE_STATUSES = List.of(PENDING_LOGISTICS, PICKUP_SCHEDULED);

    /** Logistics may report a problem from these. */
    public static final List<TransferStatus> EXCEPTION_ALLOWED_STATUSES = List.of(PICKUP_SCHEDULED, IN_TRANSIT, DELIVERED);

    /** Not finished yet (counted as "active" on the dashboards). */
    public static final List<TransferStatus> ACTIVE_STATUSES = List.of(PENDING_LOGISTICS, PICKUP_SCHEDULED, IN_TRANSIT, DELIVERED);

    /** The normal steps, in order, used to build the timeline. */
    public static final List<TransferStatus> NORMAL_STEPS = List.of(PENDING_LOGISTICS, PICKUP_SCHEDULED, IN_TRANSIT, DELIVERED, RECEIVED);

    private final String label;

    TransferStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
