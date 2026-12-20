package com.equipcare.inventory.constants;

/**
 * Fixed text values used by inventory-service, kept in one place (no "magic strings" in the logic).
 */
public final class InventoryConstants {

    // ---- Id formats: prefix + number from a database sequence ----
    /** CAT-001 */
    public static final String CATEGORY_ID_FORMAT = "CAT-%03d";
    /** MOD-012 */
    public static final String MODEL_ID_FORMAT = "MOD-%03d";
    /** EQ-VNT-000013: category code + 6-digit number. */
    public static final String ASSET_ID_FORMAT = "EQ-%s-%06d";
    /** RES-006 */
    public static final String RESERVE_ID_FORMAT = "RES-%03d";
    /** HIST-000011 */
    public static final String HISTORY_ID_FORMAT = "HIST-%06d";
    /** EXP-000001 */
    public static final String EXPENSE_ID_FORMAT = "EXP-%06d";
    /** REQ-000003 */
    public static final String REQUEST_ID_FORMAT = "REQ-%06d";
    /** ALLOC-000001 */
    public static final String ALLOCATION_ID_FORMAT = "ALLOC-%06d";
    /** TRF-000001 */
    public static final String TRANSFER_ID_FORMAT = "TRF-%06d";

    /** Value React sends in ?hospitalId= to mean "the central warehouse" (assets with no hospital). */
    public static final String CENTRAL_WAREHOUSE_FILTER = "CENTRAL";

    /** Status text org-service uses for an active hospital. */
    public static final String ACTIVE_HOSPITAL_STATUS = "ACTIVE";

    /** The three pool splits of a category must add up to this. */
    public static final int FULL_PERCENT = 100;

    /** Used when the Inventory Manager retires an asset without typing a reason. */
    public static final String DEFAULT_RETIRE_REASON = "End of life";

    // ---- Audit log entity types ----
    public static final String AUDIT_ENTITY_CATEGORY = "equipment_category";
    public static final String AUDIT_ENTITY_MODEL = "equipment_model";
    public static final String AUDIT_ENTITY_ASSET = "equipment_asset";
    public static final String AUDIT_ENTITY_RESERVE = "hospital_reserve";
    public static final String AUDIT_ENTITY_REQUEST = "equipment_request";
    public static final String AUDIT_ENTITY_ALLOCATION = "allocation";
    public static final String AUDIT_ENTITY_TRANSFER = "transfer";

    // ---- React routes put into notifications and dashboard alerts (linkPath) ----
    public static final String LINK_INVENTORY_EQUIPMENT = "/inventory/equipment";
    public static final String LINK_INVENTORY_RESERVES = "/inventory/categories-models";
    public static final String LINK_HOSPITAL_INVENTORY = "/hospital/inventory";
    public static final String LINK_HOSPITAL_RESERVES = "/hospital/reserves";
    public static final String LINK_MAINTENANCE_QUEUE = "/maintenance/queue";
    public static final String LINK_SANITIZATION_QUEUE = "/sanitization/queue";
    public static final String LINK_INVENTORY_REQUESTS = "/inventory/requests";
    /** Deep link that opens the "Review & Match" modal of one request: add the request id after it. */
    public static final String LINK_INVENTORY_REQUEST_DETAIL = "/inventory/requests?requestId=";
    public static final String LINK_INVENTORY_TRANSFERS = "/inventory/transfers";
    public static final String LINK_HOSPITAL_REQUESTS = "/hospital/requests";
    public static final String LINK_HOSPITAL_DELIVERIES = "/hospital/deliveries";
    public static final String LINK_LOGISTICS_TRANSFER_ORDERS = "/logistics/transfer-orders";
    public static final String LINK_LOGISTICS_IN_TRANSIT = "/logistics/in-transit";

    // ---- Error messages shown to the user ----
    public static final String ORG_SERVICE_DOWN_MESSAGE = "Organization service is not available. Please try again later.";
    public static final String OTHER_HOSPITAL_ASSET_MESSAGE = "You can only access equipment of your own hospital";
    public static final String NO_HOSPITAL_ON_ACCOUNT_MESSAGE = "Your account is not linked to a hospital";
    public static final String OTHER_HOSPITAL_REQUEST_MESSAGE = "You can only access requests of your own hospital";
    public static final String OTHER_HOSPITAL_TRANSFER_MESSAGE = "You can only access transfers to your own hospital";
    // Phase 8: date check of the "schedule pickup" form.
    public static final String PICKUP_DATE_IN_PAST_MESSAGE = "Pickup date cannot be in the past";
    public static final String CANCEL_AFTER_DISPATCH_MESSAGE = "Cannot cancel after dispatch; record a transfer exception instead";

    /** Text used for the central warehouse in messages (it has no hospital id). */
    public static final String CENTRAL_WAREHOUSE_NAME = "Central warehouse";

    /** Used when a hospital rejects a delivery without typing a reason. */
    public static final String DEFAULT_REJECT_RECEIPT_REASON = "Rejected at receiving dock";

    // ---- Phase 4: readiness (maintenance and sanitization) ----
    public static final String AUDIT_ENTITY_EXPENSE = "expense";
    public static final String LINK_INVENTORY_READINESS = "/inventory/readiness";
    /** Reason written on the sanitization request that "release for sanitization" opens. */
    public static final String POST_USE_SANITIZATION_REASON = "Post-use sanitization after clinical use";
    public static final String ASSET_NOT_WORKABLE_MESSAGE = "Readiness cannot be changed while the asset is ";
    public static final String WRONG_CHECK_TYPE_MESSAGE = "Your role cannot record this type of check";
    public static final String HOSPITAL_MANAGER_READINESS_MESSAGE =
            "A Hospital Manager can only mark equipment as needing maintenance";

    // ---- Phase 5: rental pool (assets that rental-service lists in its catalog) ----
    public static final String NOT_RENTAL_POOL_MESSAGE = "Asset is not in the rental pool: ";
    /** Resource name in the 404 message "Rental-pool asset not found with id: ...". */
    public static final String RENTAL_POOL_ASSET_RESOURCE = "Rental-pool asset";
    public static final String RENTAL_RESERVE_NOT_AVAILABLE_MESSAGE = "Asset %s cannot be reserved for rental while it is %s";
    public static final String RENTAL_RESERVE_NOT_READY_MESSAGE = "Asset %s is not ready for rental: %s";
    public static final String RENTAL_RELEASE_NOT_RESERVED_MESSAGE = "Asset %s cannot be released because it is %s, not RESERVED";
    // Phase 6: rental delivery and return
    public static final String RENTAL_WRONG_START_STATUS_MESSAGE = "Asset %s cannot go from %s by %s";
    public static final String RENTAL_ACTION_NOT_ALLOWED_MESSAGE = "Your role may not do %s on a rental-pool asset";

    // ---- Phase 7: scheduled jobs ----
    public static final String SCHEDULER_RUN_ID_FORMAT = "RUN-%06d";
    public static final String LINK_MAINTENANCE_CALIBRATION = "/maintenance/calibration";
    public static final String UNKNOWN_JOB_MESSAGE = "Unknown job: %s";
    public static final String MAINTENANCE_SERVICE_DOWN_FOR_TICKETS_MESSAGE =
            "maintenance-service could not create the automatic tickets: %s";

    /** Private constructor: nobody should create an object of this class. */
    private InventoryConstants() {
    }
}
