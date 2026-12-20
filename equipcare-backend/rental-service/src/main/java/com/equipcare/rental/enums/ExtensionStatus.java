package com.equipcare.rental.enums;

/** Life of an extension request: the owning Hospital Manager approves or rejects; the renter may cancel. */
public enum ExtensionStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED
}
