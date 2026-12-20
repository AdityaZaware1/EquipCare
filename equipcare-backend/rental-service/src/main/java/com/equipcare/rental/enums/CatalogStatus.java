package com.equipcare.rental.enums;

/**
 * Rental state of one catalog item (one physical device).
 * Phase 5 uses AVAILABLE and RESERVED; RENTED and RETURN_IN_PROGRESS are set in Phase 6.
 */
public enum CatalogStatus {
    AVAILABLE,
    RESERVED,
    RENTED,
    RETURN_IN_PROGRESS,
    UNAVAILABLE
}
