package com.equipcare.rental.enums;

/** Phase 7: what the RENTAL_DUE_CHECK job did with one overdue rental. */
public enum OverdueRentalOutcome {
    /** An automatic return (AUTO_DUE_DATE) was started. */
    RETURN_STARTED,
    /** An extension is waiting: the Hospital Manager was told (once) instead of returning the device. */
    EXTENSION_ALERT_SENT,
    /** Nothing to do (already handled, or the rental changed in the meantime). */
    NOTHING
}
