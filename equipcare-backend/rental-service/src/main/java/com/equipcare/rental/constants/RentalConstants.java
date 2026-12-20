package com.equipcare.rental.constants;

import java.util.List;

/**
 * Fixed text values used by rental-service, kept in one place (no "magic strings" in the logic).
 */
public final class RentalConstants {

    // ---- Id formats: prefix + number from a database sequence ----
    public static final String CATALOG_ITEM_ID_FORMAT = "RC-%06d";
    public static final String RENTAL_REQUEST_ID_FORMAT = "RR-%06d";
    public static final String CONTRACT_NO_FORMAT = "CNT-%06d";
    public static final String RENTAL_ID_FORMAT = "RNT-%06d";
    public static final String EXTENSION_ID_FORMAT = "EXT-%06d";
    public static final String RETURN_ID_FORMAT = "RET-%06d";
    public static final String RECALL_ID_FORMAT = "REC-%06d";

    // ---- Values that come from inventory-service (names of its enums) ----
    public static final String ASSET_STATUS_AVAILABLE = "AVAILABLE";
    public static final String SANITIZATION_CERTIFIED_CLEAN = "CERTIFIED_CLEAN";
    /** Only devices in these conditions may go to a renter. */
    public static final List<String> RENTABLE_CONDITIONS = List.of("EXCELLENT", "GOOD");

    // ---- "Why can't I book this?" reasons (shown on the catalog cards) ----
    public static final String REASON_NOT_PUBLISHED = "Not published";
    public static final String REASON_CATALOG_STATUS = "Currently ";
    public static final String REASON_READINESS_UNAVAILABLE = "Readiness check unavailable";
    public static final String REASON_NOT_IN_RENTAL_POOL = "Equipment is no longer in the rental pool";
    public static final String REASON_ASSET_STATUS = "Equipment status is ";
    public static final String REASON_MAINTENANCE_BLOCKED = "Maintenance, calibration or inspection not cleared";
    public static final String REASON_NOT_CLEAN = "Not certified clean";
    public static final String REASON_CONDITION = "Condition is ";

    // ---- Audit log entity types ----
    public static final String AUDIT_ENTITY_CATALOG_ITEM = "catalog_item";
    public static final String AUDIT_ENTITY_RENTAL_REQUEST = "rental_request";
    public static final String AUDIT_ENTITY_RENTAL = "rental";
    public static final String AUDIT_ENTITY_EXTENSION = "rental_extension";
    public static final String AUDIT_ENTITY_RETURN = "return_request";

    // ---- React routes put into notifications (linkPath) ----
    public static final String LINK_HOSPITAL_RENTAL_REQUESTS = "/hospital/rental-requests";
    public static final String LINK_RENTER_REQUESTS = "/renter/requests";
    public static final String LINK_LOGISTICS_DASHBOARD = "/logistics/dashboard";
    public static final String LINK_RENTER_RENTALS = "/renter/rentals";
    public static final String LINK_HOSPITAL_RENTAL_HISTORY = "/hospital/rental-history";
    public static final String LINK_HOSPITAL_RETURNS = "/hospital/returns";
    public static final String LINK_MAINTENANCE_QUEUE = "/maintenance/queue";
    public static final String LINK_SANITIZATION_QUEUE = "/sanitization/queue";

    // ---- Address text used when org-service cannot give the hospital's address ----
    public static final String ADDRESS_SEPARATOR = ", ";

    // ---- Error messages shown to the user ----
    public static final String INVENTORY_SERVICE_DOWN_MESSAGE =
            "Inventory service is not available. Nothing was saved. Please try again later.";
    public static final String NO_HOSPITAL_ON_ACCOUNT_MESSAGE = "Your account is not linked to a hospital";
    public static final String OTHER_HOSPITAL_ITEM_MESSAGE = "You can only manage catalog items of your own hospital";
    public static final String OTHER_HOSPITAL_ASSET_MESSAGE = "You can only list equipment of your own hospital";
    public static final String NOT_RENTAL_POOL_MESSAGE = "Asset %s is not in the rental pool";
    public static final String ALREADY_LISTED_MESSAGE = "Asset %s is already listed in the catalog";
    public static final String UNPUBLISH_NOT_AVAILABLE_MESSAGE =
            "Cannot unpublish while the item is %s. Wait until the rental request is finished.";
    public static final String ALREADY_IN_CART_MESSAGE = "Already in cart";
    public static final String ONLY_PUBLISHED_IN_CART_MESSAGE = "Only published items can be added to the cart";
    public static final String NOT_BOOKABLE_MESSAGE = "This equipment cannot be booked: ";
    public static final String DELIVERY_ADDRESS_REQUIRED_MESSAGE = "Please enter the delivery address";
    public static final String START_DATE_IN_PAST_MESSAGE = "Start date cannot be in the past";
    public static final String END_BEFORE_START_MESSAGE = "End date must be on or after the start date";
    public static final String MIN_DAYS_MESSAGE = "Minimum rental period for this equipment is %d day(s)";
    public static final String MAX_DAYS_MESSAGE = "A rental can be at most %d days";
    public static final String MAX_PENDING_MESSAGE = "You already have %d pending requests. Wait for a decision or cancel one.";
    public static final String NOT_OWN_REQUEST_MESSAGE = "You can only access your own rental requests";
    public static final String OTHER_HOSPITAL_REQUEST_MESSAGE = "Only the owning Hospital Manager can access this rental request";
    public static final String NOT_PENDING_MESSAGE = "Request %s has already been processed (%s)";
    public static final String REJECT_NOTES_REQUIRED_MESSAGE = "Please enter a reason for the rejection";
    public static final String NOT_OWN_RENTAL_MESSAGE = "You can only access your own rentals";
    public static final String OTHER_HOSPITAL_RENTAL_MESSAGE = "You can only access rentals of your own hospital";

    // ---- Phase 6 error messages ----
    public static final String LOGISTICS_SERVICE_DOWN_MESSAGE =
            "Logistics service is not available. Nothing was saved. Please try again later.";
    public static final String MAINTENANCE_SERVICE_DOWN_MESSAGE =
            "Maintenance service is not available. Nothing was saved. Please try again later.";
    public static final String RENTAL_WRONG_STATUS_MESSAGE = "Rental %s is %s, so it cannot be %s";
    public static final String RETURN_WRONG_STATUS_MESSAGE = "Return %s is %s, so it cannot be %s";
    public static final String RETURN_OF_OTHER_RENTAL_MESSAGE = "Return %s does not belong to rental %s";
    public static final String DELIVERY_JOB_EXISTS_MESSAGE = "Rental %s already has a delivery job (%s)";
    public static final String EXTENSION_PENDING_EXISTS_MESSAGE = "There is already a pending extension request for this rental";
    public static final String EXTENSION_END_DATE_MESSAGE = "The new end date must be after the current end date (%s)";
    public static final String EXTENSION_NOT_PENDING_MESSAGE = "Extension %s has already been processed (%s)";
    public static final String EXTENSION_RENTAL_CHANGED_MESSAGE =
            "The rental changed after this extension was requested. Please ask the renter to request it again.";
    public static final String NOT_OWN_EXTENSION_MESSAGE = "You can only cancel your own extension requests";
    public static final String PREFERRED_DATE_IN_PAST_MESSAGE = "The preferred pickup date cannot be in the past";
    public static final String NOT_READY_MESSAGE = "The equipment is not ready yet: ";
    public static final String NOT_OWN_RETURN_MESSAGE = "You can only access your own returns";
    public static final String OTHER_HOSPITAL_RETURN_MESSAGE = "Only the owning Hospital Manager can do this";

    // ---- Phase 7: scheduled jobs and reports ----
    public static final String SCHEDULER_RUN_ID_FORMAT = "RUN-%06d";
    public static final String UNKNOWN_JOB_MESSAGE = "Unknown job: %s";
    public static final String AUTO_RETURN_REASON_FORMAT = "Rental period ended on %s";
    public static final String HOSPITAL_ID_REQUIRED_MESSAGE = "Please choose a hospital (hospitalId)";

    /** Private constructor: nobody should create an object of this class. */
    private RentalConstants() {
    }
}
