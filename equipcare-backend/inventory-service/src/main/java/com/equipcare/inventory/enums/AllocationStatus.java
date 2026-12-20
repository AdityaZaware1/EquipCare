package com.equipcare.inventory.enums;

import java.util.List;

/** Where an allocation is in its life. It follows its transfer. */
public enum AllocationStatus {
    PENDING_DISPATCH,
    IN_TRANSIT,
    DELIVERED_PENDING_RECEIPT,
    COMPLETED,
    CANCELLED,
    EXCEPTION;

    /** Finished allocations cannot be cancelled any more. */
    public static final List<AllocationStatus> FINISHED_STATUSES = List.of(COMPLETED, CANCELLED, EXCEPTION);
}
