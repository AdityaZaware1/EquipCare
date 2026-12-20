package com.equipcare.inventory.service;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Result of checking one hospital reserve rule (see ReserveEvaluator).
 * Phase 3 reuses it to stop an allocation that would empty a hospital's reserve.
 */
@Getter
@AllArgsConstructor
public class ReserveEvaluation {

    /** Units at the hospital that count for the rule (not RENTAL_POOL, not RETIRED/LOST). */
    private final int currentCount;

    /** Of those, the units that can be used right now. */
    private final int usableCount;

    /** The floor: max(minimumQuantity, ceil(currentCount x reservePercentage / 100)). */
    private final int requiredMinimum;

    /** True when the rule is ACTIVE and usableCount is below requiredMinimum. */
    private final boolean violated;
}
