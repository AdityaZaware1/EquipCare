package com.equipcare.common.constants;

/**
 * Phase 8: the form rules for phone numbers and emails, written in ONE place.
 *
 * Every request DTO uses them like this:
 *   @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
 *
 * The React app has the same rules in src/constants/validationRules.js,
 * so the user sees the same message before and after sending the form.
 */
public final class ValidationConstants {

    /** Indian mobile number: exactly 10 digits, the first one is 6, 7, 8 or 9. Stored without +91. */
    public static final String PHONE_REGEX = "^[6-9][0-9]{9}$";
    public static final String PHONE_MESSAGE = "Enter a valid 10-digit mobile number starting with 6, 7, 8 or 9.";

    /**
     * name@domain.tld - stricter than @Email, which also accepts "a@b" (no dot in the domain).
     */
    public static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    public static final String EMAIL_MESSAGE = "Enter a valid email address (e.g., name@hospital.org).";
    public static final int EMAIL_MAX_LENGTH = 120;

    private ValidationConstants() {
        // Only constants. Nobody should create an object of this class.
    }
}
