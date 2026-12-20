package com.equipcare.common.constants;

import java.util.List;

/**
 * The 7 user roles of EquipCare, written in ONE place.
 *
 * Always use these constants instead of typing the text by hand, for example:
 *   if (RoleConstants.GROUP_ADMIN.equals(user.getRoleId())) { ... }
 *
 * The values match the role ids used in the prototype (data/roles.json),
 * so the existing data can be imported without changes.
 */
public final class RoleConstants {

    public static final String GROUP_ADMIN = "ROLE-ADMIN";
    public static final String INVENTORY_MANAGER = "ROLE-INV-MGR";
    public static final String HOSPITAL_MANAGER = "ROLE-HOSP-MGR";
    public static final String MAINTENANCE = "ROLE-MAINT";
    public static final String SANITIZATION = "ROLE-SANITIZATION";
    public static final String LOGISTICS = "ROLE-LOGISTICS";
    public static final String EXTERNAL_RENTER = "ROLE-EXTERNAL";

    /**
     * Phase 7: the role of the background jobs (user "SYSTEM-SCHEDULER"). It is NOT a login role:
     * it is not in BUILT_IN_ROLES, there is no user row and no role row for it, so nobody can log in with it.
     * Only a service (which holds the JWT secret) can create a token for it, see SystemTokenProvider.
     */
    public static final String SYSTEM = "ROLE-SYSTEM";

    /**
     * The 7 roles that come with the system. They can be edited, but never deactivated,
     * otherwise nobody could log in for that job any more.
     */
    public static final List<String> BUILT_IN_ROLES = List.of(
            GROUP_ADMIN,
            INVENTORY_MANAGER,
            HOSPITAL_MANAGER,
            MAINTENANCE,
            SANITIZATION,
            LOGISTICS,
            EXTERNAL_RENTER
    );

    // ------------------------------------------------------------------
    // Ready-made security rules for @PreAuthorize on controller methods.
    //
    // Example:   @PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
    //
    // Why "hasAuthority" and not "hasRole"? hasRole('X') secretly adds the
    // prefix "ROLE_" (with underscore). Our role ids already look like
    // "ROLE-ADMIN" (with a hyphen), so we compare the exact text instead.
    //
    // These are "compile-time constants" (built only from other constants),
    // which is what Java requires for a value inside an annotation.
    // ------------------------------------------------------------------

    /** Any user with a valid login token. */
    public static final String IS_LOGGED_IN = "isAuthenticated()";

    /** Only the background jobs (Phase 7). Use it together with other roles, never alone on a page for people. */
    public static final String IS_SYSTEM = "hasAuthority('" + SYSTEM + "')";

    /** Only the Group Admin. */
    public static final String IS_GROUP_ADMIN = "hasAuthority('" + GROUP_ADMIN + "')";

    /** Only the Central Inventory Manager. */
    public static final String IS_INVENTORY_MANAGER = "hasAuthority('" + INVENTORY_MANAGER + "')";

    /** Only a Hospital Manager. */
    public static final String IS_HOSPITAL_MANAGER = "hasAuthority('" + HOSPITAL_MANAGER + "')";

    /** "Staff" = any logged-in user except an external renter (custom roles made by the admin are staff too). */
    public static final String IS_STAFF = "isAuthenticated() and !hasAuthority('" + EXTERNAL_RENTER + "')";

    /** Who may look at equipment assets: every built-in staff role (Hospital Managers only see their own hospital). */
    public static final String IS_ASSET_VIEWER = "hasAnyAuthority('"
            + INVENTORY_MANAGER + "', '"
            + HOSPITAL_MANAGER + "', '"
            + MAINTENANCE + "', '"
            + SANITIZATION + "', '"
            + LOGISTICS + "', '"
            + GROUP_ADMIN + "')";

    /** Inventory Manager, Group Admin or Hospital Manager (used for reserves and the inventory dashboard). */
    public static final String IS_INVENTORY_MANAGER_ADMIN_OR_HOSPITAL_MANAGER = "hasAnyAuthority('"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "', '"
            + HOSPITAL_MANAGER + "')";

    /** Only the Logistics team. */
    public static final String IS_LOGISTICS = "hasAuthority('" + LOGISTICS + "')";

    /** Inventory Manager or Group Admin (used for the allocation list). */
    public static final String IS_INVENTORY_MANAGER_OR_GROUP_ADMIN = "hasAnyAuthority('"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "')";

    /** Who may look at transfers: Inventory Manager, Logistics, Group Admin, Hospital Manager (only transfers to their hospital). */
    public static final String IS_TRANSFER_VIEWER = "hasAnyAuthority('"
            + INVENTORY_MANAGER + "', '"
            + LOGISTICS + "', '"
            + GROUP_ADMIN + "', '"
            + HOSPITAL_MANAGER + "')";

    /** Logistics or Inventory Manager (used for the logistics dashboard). */
    public static final String IS_LOGISTICS_OR_INVENTORY_MANAGER = "hasAnyAuthority('"
            + LOGISTICS + "', '"
            + INVENTORY_MANAGER + "')";

    // ---- Phase 4: maintenance and sanitization ----

    /** Only the Maintenance (biomedical) team. */
    public static final String IS_MAINTENANCE = "hasAuthority('" + MAINTENANCE + "')";

    /** Only the Sanitization team. */
    public static final String IS_SANITIZATION = "hasAuthority('" + SANITIZATION + "')";

    /** Who may look at the readiness screen: Inventory Manager, Maintenance, Sanitization, Group Admin. */
    public static final String IS_READINESS_VIEWER = "hasAnyAuthority('"
            + INVENTORY_MANAGER + "', '"
            + MAINTENANCE + "', '"
            + SANITIZATION + "', '"
            + GROUP_ADMIN + "')";

    /**
     * Who may change an asset's readiness (called by maintenance-service with the user's token):
     * Maintenance, Sanitization, and a Hospital Manager (only "maintenance required" when raising a ticket).
     */
    public static final String IS_READINESS_UPDATER = "hasAnyAuthority('"
            + MAINTENANCE + "', '"
            + SANITIZATION + "', '"
            + HOSPITAL_MANAGER + "')";

    /** Who may read maintenance / calibration / inspection records (Hospital Managers: own hospital only). */
    public static final String IS_MAINTENANCE_RECORD_VIEWER = "hasAnyAuthority('"
            + MAINTENANCE + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "', '"
            + HOSPITAL_MANAGER + "')";

    /** Who may read maintenance tickets (Hospital Managers: own hospital, renters: their own tickets). */
    public static final String IS_TICKET_VIEWER = "hasAnyAuthority('"
            + MAINTENANCE + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "', '"
            + HOSPITAL_MANAGER + "', '"
            + EXTERNAL_RENTER + "')";

    /** Who may read sanitization requests and certificates (Hospital Managers: own hospital only). */
    public static final String IS_SANITIZATION_VIEWER = "hasAnyAuthority('"
            + SANITIZATION + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "', '"
            + HOSPITAL_MANAGER + "')";

    /** Maintenance, Inventory Manager or Group Admin (maintenance dashboard). */
    public static final String IS_MAINTENANCE_INVENTORY_OR_ADMIN = "hasAnyAuthority('"
            + MAINTENANCE + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "')";

    /** Sanitization, Inventory Manager or Group Admin (sanitization dashboard). */
    public static final String IS_SANITIZATION_INVENTORY_OR_ADMIN = "hasAnyAuthority('"
            + SANITIZATION + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "')";

    // ---- Phase 5: rental marketplace ----

    /** Only an External Renter. */
    public static final String IS_EXTERNAL_RENTER = "hasAuthority('" + EXTERNAL_RENTER + "')";

    /**
     * Who may browse the rental catalog and rental requests: External Renter (published items, own requests),
     * Hospital Manager (own hospital), Inventory Manager and Group Admin.
     */
    public static final String IS_CATALOG_VIEWER = "hasAnyAuthority('"
            + EXTERNAL_RENTER + "', '"
            + HOSPITAL_MANAGER + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "')";

    /** Who may read rentals: the catalog viewers plus the Logistics team (they deliver them in Phase 6). */
    public static final String IS_RENTAL_VIEWER = "hasAnyAuthority('"
            + EXTERNAL_RENTER + "', '"
            + HOSPITAL_MANAGER + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "', '"
            + LOGISTICS + "')";

    /**
     * Who may change the rental status of a rental-pool asset in inventory-service (called by rental-service
     * with the user's token): the renter who submits or cancels, the Hospital Manager who rejects or confirms
     * a return, and (Phase 6) the Logistics team whose delivery steps move the device.
     */
    public static final String IS_RENTAL_STATUS_UPDATER = "hasAnyAuthority('"
            + HOSPITAL_MANAGER + "', '"
            + EXTERNAL_RENTER + "', '"
            + LOGISTICS + "')";

    // ---- Phase 6: rental operations (logistics, OTP, returns) ----

    /** Logistics or Group Admin (job queue, deliveries, drivers, logistics rental dashboard). */
    public static final String IS_LOGISTICS_OR_GROUP_ADMIN = "hasAnyAuthority('"
            + LOGISTICS + "', '"
            + GROUP_ADMIN + "')";

    /**
     * Who may create a logistics job (called by rental-service with the user's token): the Hospital Manager
     * who approves or recalls, the renter who asks for a return, and Inventory Manager / Group Admin
     * (manual "create the missing delivery job" fallback), and (Phase 7) the system user of the
     * RENTAL_DUE_CHECK job, which starts automatic returns.
     */
    public static final String IS_LOGISTICS_JOB_CREATOR = "hasAnyAuthority('"
            + HOSPITAL_MANAGER + "', '"
            + EXTERNAL_RENTER + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "', '"
            + SYSTEM + "')";

    /** Who may read a delivery: Logistics, Group Admin, and the receiver (renter / Hospital Manager, checked in the service). */
    public static final String IS_DELIVERY_VIEWER = "hasAnyAuthority('"
            + LOGISTICS + "', '"
            + GROUP_ADMIN + "', '"
            + HOSPITAL_MANAGER + "', '"
            + EXTERNAL_RENTER + "')";

    /** Hospital Manager or External Renter (for example "resend OTP" by the receiver, or raising a ticket). */
    public static final String IS_HOSPITAL_MANAGER_OR_EXTERNAL_RENTER = "hasAnyAuthority('"
            + HOSPITAL_MANAGER + "', '"
            + EXTERNAL_RENTER + "')";

    /**
     * Who may tell rental-service "this rental-pool asset is ready again" (inventory-service calls it with the
     * token of the user whose readiness update made the asset AVAILABLE).
     */
    public static final String IS_RENTAL_ASSET_READY_NOTIFIER = "hasAnyAuthority('"
            + MAINTENANCE + "', '"
            + SANITIZATION + "', '"
            + INVENTORY_MANAGER + "')";

    /** Who may read sanitization requests: the sanitization viewers plus renters (only the requests they raised). */
    public static final String IS_SANITIZATION_REQUEST_VIEWER = "hasAnyAuthority('"
            + SANITIZATION + "', '"
            + INVENTORY_MANAGER + "', '"
            + GROUP_ADMIN + "', '"
            + HOSPITAL_MANAGER + "', '"
            + EXTERNAL_RENTER + "')";

    // ---- Phase 7: scheduled jobs, reports, support tickets ----

    /** Who may ask maintenance-service for automatic tickets: the ASSET_SCHEDULE_CHECK job, Group Admin, Inventory Manager. */
    public static final String IS_AUTO_TICKET_CREATOR = "hasAnyAuthority('"
            + SYSTEM + "', '"
            + GROUP_ADMIN + "', '"
            + INVENTORY_MANAGER + "')";

    /** Who may read support tickets: Logistics and Group Admin (all), renters (only their own, checked in the service). */
    public static final String IS_SUPPORT_TICKET_VIEWER = "hasAnyAuthority('"
            + LOGISTICS + "', '"
            + GROUP_ADMIN + "', '"
            + EXTERNAL_RENTER + "')";

    /** Who may raise a support ticket: Logistics and renters (about their own delivery or pickup). */
    public static final String IS_SUPPORT_TICKET_CREATOR = "hasAnyAuthority('"
            + LOGISTICS + "', '"
            + EXTERNAL_RENTER + "')";

    /** Who may read the hospital branch report: Hospital Manager (own hospital), Inventory Manager, Group Admin. */
    public static final String IS_BRANCH_REPORT_VIEWER = IS_INVENTORY_MANAGER_ADMIN_OR_HOSPITAL_MANAGER;

    /** Private constructor: nobody should create an object of this class. */
    private RoleConstants() {
    }
}
