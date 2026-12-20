package com.equipcare.inventory.service;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * How many units of a model a hospital can give away without breaking its reserve rules.
 * Built by ReserveHeadroomCalculator.
 */
@Getter
@AllArgsConstructor
public class ReserveHeadroom {

    /** False = no ACTIVE reserve rule covers this model at this hospital (no limit). */
    private final boolean ruleFound;

    /** usableCount - requiredMinimum of the strictest rule (never below 0). */
    private final int headroom;

    private final int usableCount;

    private final int requiredMinimum;

    /** "No limit" result, used for the central warehouse and for hospitals without a matching rule. */
    public static ReserveHeadroom noRule() {
        return new ReserveHeadroom(false, 0, 0, 0);
    }

    /** How many of the eligible units may really be taken. */
    public int limitPick(int eligibleCount) {
        if (!ruleFound) {
            return eligibleCount;
        }
        return Math.min(eligibleCount, headroom);
    }

    /** Text shown next to the source, for example "Reserve floor: keep 2 of 3". Null when there is no rule. */
    public String toNote() {
        if (!ruleFound) {
            return null;
        }
        return "Reserve floor: keep " + requiredMinimum + " of " + usableCount;
    }
}
