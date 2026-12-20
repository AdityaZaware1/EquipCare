package com.equipcare.inventory.enums;

import java.util.List;

/** Where an equipment request is in its life. */
public enum RequestStatus {
    PENDING,
    AWAITING_AVAILABILITY,
    PARTIALLY_APPROVED,
    APPROVED,
    REJECTED,
    CANCELLED;

    /** "Open" = the Inventory Manager can still act on it (allocate, reject, wait). */
    public static final List<RequestStatus> OPEN_STATUSES = List.of(PENDING, AWAITING_AVAILABILITY, PARTIALLY_APPROVED);

    /** The Hospital Manager may cancel only before anything was allocated. */
    public static final List<RequestStatus> CANCELLABLE_STATUSES = List.of(PENDING, AWAITING_AVAILABILITY);
}
