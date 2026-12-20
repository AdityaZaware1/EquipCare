package com.equipcare.auth.constants;

/**
 * Fixed text values used by auth-service, kept in one place (no "magic strings" in the logic).
 */
public final class AuthConstants {

    // ---- Id formats: prefix + number from a database sequence ----
    /** EMP-014: "EMP-" + the number with at least 3 digits. */
    public static final String EMPLOYEE_ID_FORMAT = "EMP-%03d";
    /** EXT-001: "EXT-" + the number with at least 3 digits. */
    public static final String RENTER_ID_FORMAT = "EXT-%03d";

    // ---- Error messages shown to the user (the API contract fixes these texts) ----
    public static final String INVALID_LOGIN_MESSAGE = "Invalid email/user ID or password";
    public static final String INACTIVE_ACCOUNT_MESSAGE = "Your account is inactive. Contact the Group Admin.";
    public static final String DUPLICATE_EMAIL_MESSAGE = "Email is already registered";
    public static final String CANNOT_DEACTIVATE_SELF_MESSAGE = "You cannot deactivate your own account";
    public static final String ORG_SERVICE_DOWN_MESSAGE = "Organization service is not available. Please try again later.";
    public static final String RENTER_ROLE_NOT_ALLOWED_MESSAGE =
            "External renters sign up themselves. Choose a staff role.";

    // ---- Audit log values ----
    public static final String AUDIT_ENTITY_USER = "user";

    /** Private constructor: nobody should create an object of this class. */
    private AuthConstants() {
    }
}
