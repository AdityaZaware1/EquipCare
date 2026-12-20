package com.equipcare.logistics.constants;

/**
 * Fixed text values used by logistics-service, kept in one place (no "magic strings" in the logic).
 */
public final class LogisticsConstants {

    // ---- Id formats: prefix + number from a database sequence ----
    public static final String PERSONNEL_ID_FORMAT = "DP-%03d";
    public static final String JOB_ID_FORMAT = "LJ-%06d";
    public static final String DELIVERY_ID_FORMAT = "DLV-%06d";

    // ---- Values of the ?status= filter of GET /deliveries ----
    public static final String DELIVERY_FILTER_ACTIVE = "active";
    public static final String DELIVERY_FILTER_COMPLETED = "completed";

    // ---- Audit log entity types ----
    public static final String AUDIT_ENTITY_JOB = "logistics_job";
    public static final String AUDIT_ENTITY_DELIVERY = "delivery";
    public static final String AUDIT_ENTITY_PERSONNEL = "delivery_personnel";

    // ---- React routes put into notifications (linkPath) ----
    public static final String LINK_LOGISTICS_JOBS = "/logistics/rental-jobs";
    public static final String LINK_RENTER_RENTALS = "/renter/rentals";
    public static final String LINK_HOSPITAL_RETURNS = "/hospital/returns";

    // ---- Error messages shown to the user ----
    public static final String RENTAL_SERVICE_DOWN_MESSAGE =
            "Rental service is not available. Nothing was saved. Please try again later.";
    public static final String JOB_NOT_PENDING_MESSAGE = "Job %s is already %s";
    public static final String DRIVER_NOT_AVAILABLE_MESSAGE = "Driver %s is not available (%s)";
    public static final String RECEIVER_REQUIRED_MESSAGE = "A rental delivery needs the receiver (the renter)";
    public static final String RETURN_ID_REQUIRED_MESSAGE = "A return pickup needs the return id";
    public static final String DELIVERY_FINISHED_MESSAGE = "Delivery %s is already delivered";
    public static final String DELIVERED_ONLY_BY_OTP_MESSAGE =
            "Delivered can only be reached by verifying the receiver's OTP";
    public static final String NEXT_STAGE_ONLY_MESSAGE = "The next stage of delivery %s is %s";
    public static final String REACH_DESTINATION_FIRST_MESSAGE = "Mark the delivery as Reached Destination first";
    public static final String WRONG_OTP_MESSAGE = "Incorrect OTP (%d attempts left)";
    public static final String OTP_LOCKED_MESSAGE =
            "Too many wrong OTP attempts. Ask the receiver to send a new OTP.";
    public static final String NOT_RECEIVER_MESSAGE = "Only the receiver of this delivery can do this";
    public static final String NOT_OWN_DELIVERY_MESSAGE = "You can only see deliveries of your own rentals";
    public static final String NO_HOSPITAL_ON_ACCOUNT_MESSAGE = "Your account is not linked to a hospital";
    public static final String BUSY_IS_AUTOMATIC_MESSAGE =
            "BUSY is set automatically when a job is assigned. Choose AVAILABLE or OFF_DUTY.";
    public static final String DRIVER_ON_JOB_MESSAGE = "Driver %s is on job %s. The status changes when the job is done.";

    // ---- Phase 7: scheduled jobs, support tickets ----
    public static final String SCHEDULER_RUN_ID_FORMAT = "RUN-%06d";
    public static final String UNKNOWN_JOB_MESSAGE = "Unknown job: %s";
    public static final String SUPPORT_TICKET_ID_FORMAT = "ST-%06d";
    public static final String AUDIT_ENTITY_SUPPORT_TICKET = "support_ticket";
    public static final String LINK_LOGISTICS_SUPPORT_TICKET = "/logistics/support?ticket=";
    public static final String OVERDUE_DELIVERY_SUBJECT_FORMAT = "Delivery %s is overdue";
    public static final String NOT_OWN_SUPPORT_TICKET_MESSAGE = "You can only see your own support tickets";
    public static final String RENTER_NEEDS_DELIVERY_OR_RENTAL_MESSAGE =
            "Please choose the delivery or the rental the problem is about";
    public static final String NOT_OWN_RENTAL_MESSAGE = "You can only raise tickets about your own deliveries and rentals";
    public static final String RENTER_CANNOT_USE_URGENT_MESSAGE =
            "Renters cannot choose URGENT priority. Choose HIGH for a serious problem.";
    public static final String NO_JOB_FOR_RENTAL_MESSAGE = "No delivery or pickup was found for rental %s";
    public static final String DELIVERY_RENTAL_MISMATCH_MESSAGE = "Delivery %s does not belong to rental %s";
    public static final String SUPPORT_TICKET_NOT_OPEN_MESSAGE = "Only an OPEN ticket can be started (ticket %s is %s)";
    public static final String SUPPORT_TICKET_RESOLVED_MESSAGE = "Ticket %s is already resolved";

    /** Private constructor: nobody should create an object of this class. */
    private LogisticsConstants() {
    }
}
