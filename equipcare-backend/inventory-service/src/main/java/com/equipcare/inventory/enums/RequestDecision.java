package com.equipcare.inventory.enums;

/** What the Inventory Manager decides on a request. */
public enum RequestDecision {
    ALLOCATE,
    REJECT,
    AWAIT_AVAILABILITY
}
