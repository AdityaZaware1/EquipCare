package com.equipcare.common.validation;

import java.util.Locale;

/**
 * Phase 8: small helpers that clean phone and email values before they are saved.
 * The services call them, so the database always holds the same format:
 *   phone = 10 digits only, email = lower case.
 */
public final class InputNormalizer {

    private InputNormalizer() {
        // Only static helpers.
    }

    /** Removes spaces at both ends. Empty text becomes null. */
    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed;
    }

    /** Trimmed, lower-case email (emails are not case-sensitive). Empty text becomes null. */
    public static String normalizeEmail(String email) {
        String trimmed = trimToNull(email);
        if (trimmed == null) {
            return null;
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    /** Trimmed phone. Empty text becomes null. (The format itself is checked by @Pattern on the DTO.) */
    public static String normalizePhone(String phone) {
        return trimToNull(phone);
    }
}
