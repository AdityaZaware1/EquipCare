package com.equipcare.maintenance.constants;

import java.util.List;

/**
 * Fixed text values used by maintenance-service, kept in one place (no "magic strings" in the logic).
 */
public final class MaintenanceConstants {

    // ---- Id and certificate formats: prefix + number from a database sequence ----
    public static final String MAINTENANCE_ID_FORMAT = "MNT-%06d";
    public static final String CALIBRATION_ID_FORMAT = "CAL-%06d";
    public static final String INSPECTION_ID_FORMAT = "INSP-%06d";
    public static final String TICKET_ID_FORMAT = "MT-%06d";
    public static final String MAINTENANCE_CERTIFICATE_FORMAT = "MCERT-%06d";
    public static final String SANITIZATION_REQUEST_ID_FORMAT = "SR-%06d";
    public static final String SANITIZATION_RECORD_ID_FORMAT = "SREC-%06d";
    public static final String SANITIZATION_CERTIFICATE_FORMAT = "SAN-%06d";

    /** Operational statuses (from inventory-service) of an asset nobody may work on. */
    public static final List<String> NOT_WORKABLE_ASSET_STATUSES = List.of("RETIRED", "LOST", "IN_TRANSIT");

    /** inventory-service's operational status for "ready to use". */
    public static final String ASSET_STATUS_AVAILABLE = "AVAILABLE";

    // ---- Readiness values sent to inventory-service (names of its enums) ----
    public static final String MAINTENANCE_STATUS_REQUIRED = "REQUIRED";
    public static final String MAINTENANCE_STATUS_CLEARED = "CLEARED";

    // ---- Values sent to inventory-service for a maintenance cost ----
    public static final String EXPENSE_TYPE_MAINTENANCE = "MAINTENANCE";
    public static final String COST_CENTER_CENTRAL_BIOMED = "CENTRAL_BIOMED";

    /** Readiness filter of inventory-service that lists assets waiting for cleaning. */
    public static final String READINESS_FILTER_SANITIZATION_PENDING = "SANITIZATION_PENDING";

    // ---- Audit log entity types ----
    public static final String AUDIT_ENTITY_MAINTENANCE = "maintenance_record";
    public static final String AUDIT_ENTITY_CALIBRATION = "calibration_record";
    public static final String AUDIT_ENTITY_INSPECTION = "inspection_record";
    public static final String AUDIT_ENTITY_TICKET = "maintenance_ticket";
    public static final String AUDIT_ENTITY_SANITIZATION_REQUEST = "sanitization_request";
    public static final String AUDIT_ENTITY_SANITIZATION_RECORD = "sanitization_record";

    // ---- React routes put into notifications (linkPath) ----
    public static final String LINK_INVENTORY_READINESS = "/inventory/readiness";
    public static final String LINK_MAINTENANCE_QUEUE = "/maintenance/queue";
    public static final String LINK_SANITIZATION_QUEUE = "/sanitization/queue";
    public static final String LINK_HOSPITAL_INVENTORY = "/hospital/inventory";

    // ---- Error messages shown to the user ----
    public static final String INVENTORY_SERVICE_DOWN_MESSAGE =
            "Inventory service is not available. Nothing was saved. Please try again later.";
    public static final String OTHER_HOSPITAL_ASSET_MESSAGE = "You can only access equipment of your own hospital";
    public static final String NO_HOSPITAL_ON_ACCOUNT_MESSAGE = "Your account is not linked to a hospital";
    public static final String NOT_TICKET_OWNER_MESSAGE = "Only the person who raised this ticket can give feedback";
    // Phase 8: date checks of the request forms.
    public static final String EXPECTED_DATE_IN_PAST_MESSAGE = "The expected date cannot be in the past";
    public static final String PREFERRED_DATE_IN_PAST_MESSAGE = "The preferred date cannot be in the past";

    // ---- Phase 6: renters and returned rentals ----
    public static final String RENTAL_STATUS_ACTIVE = "ACTIVE";
    public static final String NOT_OWN_ACTIVE_RENTAL_MESSAGE =
            "You can only report equipment of your own active rental";
    public static final String RENTAL_SERVICE_DOWN_MESSAGE =
            "Rental service is not reachable right now. Please try again in a moment.";
    public static final String POST_RETURN_ISSUE_FORMAT = "Post-return check after rental %s";
    public static final String POST_RETURN_REASON_FORMAT = "Returned from rental %s (condition %s)";

    // ---- Phase 7: automatic tickets from inventory-service's ASSET_SCHEDULE_CHECK job ----
    public static final String AUTO_PREVENTIVE_ISSUE_FORMAT = "Scheduled preventive maintenance due on %s";
    public static final String AUTO_CALIBRATION_ISSUE_FORMAT = "Calibration expired (due %s)";
    public static final String AUTO_TICKET_SKIPPED_FORMAT = "Open ticket %s already exists";

    /** Private constructor: nobody should create an object of this class. */
    private MaintenanceConstants() {
    }
}
