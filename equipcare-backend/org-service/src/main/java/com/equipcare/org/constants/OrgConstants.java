package com.equipcare.org.constants;

/**
 * Fixed text values used by org-service, kept in one place (no "magic strings" in the logic).
 */
public final class OrgConstants {

    // ---- Id formats: prefix + number from a database sequence ----
    public static final String HOSPITAL_ID_FORMAT = "HOSP-%03d";
    public static final String ROLE_ID_FORMAT = "ROLE-%03d";
    public static final String AUDIT_ID_FORMAT = "AUD-%06d";
    public static final String NOTIFICATION_ID_FORMAT = "NOTIF-%06d";

    /** The settings table always has exactly one row, with this id. */
    public static final int SETTINGS_ROW_ID = 1;

    /** Pool ratios (fixed reserve + internal sharing + rental) must add up to this. */
    public static final int POOL_RATIO_TOTAL = 100;

    /** target_roles is stored as one text: "ROLE-ADMIN,ROLE-INV-MGR". */
    public static final String ROLE_LIST_SEPARATOR = ",";

    // ---- Entity types written into the audit trail ----
    public static final String ENTITY_HOSPITAL = "hospital";
    public static final String ENTITY_ROLE = "role";
    public static final String ENTITY_SETTINGS = "settings";

    // ---- Error messages shown to the user ----
    public static final String DUPLICATE_HOSPITAL_CODE_MESSAGE = "Hospital code is already in use";
    public static final String DUPLICATE_ROLE_NAME_MESSAGE = "Role name is already in use";
    public static final String BUILT_IN_ROLE_INACTIVE_MESSAGE = "Built-in roles cannot be deactivated";
    public static final String POOL_RATIO_MESSAGE = "Pool ratios must add up to 100";

    /** Private constructor: nobody should create an object of this class. */
    private OrgConstants() {
    }
}
