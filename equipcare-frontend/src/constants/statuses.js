// How each status from the backend is shown on screen.
// Copied from the prototype (EquipCare_Updated/shared/core.js -> statusPill).
//
//   key   -> the status value sent by the backend (Java enum name)
//   label -> the text the user sees
//   tone  -> the colour, matching a CSS class in base.css (pill-green, pill-red ...)
//
// New statuses are added here as each phase is built.

export const STATUS_DISPLAY = {
  // Equipment operational status
  AVAILABLE: { label: 'Available', tone: 'green' },
  RESERVED: { label: 'Reserved', tone: 'blue' },
  IN_USE: { label: 'In Use', tone: 'navy' },
  IN_TRANSIT: { label: 'In Transit', tone: 'teal' },
  MAINTENANCE: { label: 'Maintenance', tone: 'amber' },
  INSPECTION_PENDING: { label: 'Inspection Pending', tone: 'amber' },
  CALIBRATION_DUE: { label: 'Calibration Due', tone: 'red' },
  SANITIZATION_PENDING: { label: 'Sanitization Pending', tone: 'amber' },
  QUARANTINED: { label: 'Quarantined', tone: 'red' },
  RENTED: { label: 'Rented Out', tone: 'blue' },
  RETIRED: { label: 'Retired', tone: 'slate' },
  LOST: { label: 'Lost / Investigation', tone: 'red' },

  // Maintenance status (PENDING-style values are shared with the lists below)
  CLEARED: { label: 'Cleared', tone: 'green' },
  SCHEDULED: { label: 'Scheduled', tone: 'blue' },
  IN_PROGRESS: { label: 'In Progress', tone: 'amber' },
  OVERDUE: { label: 'Overdue', tone: 'red' },
  REQUIRED: { label: 'Required', tone: 'amber' },
  NOT_REQUIRED: { label: 'N/A', tone: 'slate' },

  // Calibration status (PENDING and NOT_REQUIRED are listed elsewhere in this file)
  VALID: { label: 'Valid', tone: 'green' },
  DUE_SOON: { label: 'Due Soon', tone: 'amber' },
  EXPIRED: { label: 'Expired', tone: 'red' },

  // Inspection status
  PASSED: { label: 'Passed', tone: 'green' },
  FAILED: { label: 'Failed', tone: 'red' },

  // Sanitization status
  CERTIFIED_CLEAN: { label: 'Certified Clean', tone: 'green' },
  PENDING_SANITIZATION: { label: 'Pending Sanitization', tone: 'amber' },

  // Asset condition
  EXCELLENT: { label: 'Excellent', tone: 'green' },
  GOOD: { label: 'Good', tone: 'teal' },
  NEEDS_REPAIR: { label: 'Needs Repair', tone: 'amber' },
  DAMAGED: { label: 'Damaged', tone: 'red' },
  DECOMMISSIONED: { label: 'Decommissioned', tone: 'slate' },

  // Custody status
  HOSPITAL_CUSTODY: { label: 'Hospital Custody', tone: 'navy' },
  CENTRAL_WAREHOUSE: { label: 'Central Warehouse', tone: 'teal' },
  IN_TRANSIT_LOGISTICS: { label: 'In Transit (Logistics)', tone: 'teal' },
  UNDER_INVESTIGATION: { label: 'Under Investigation', tone: 'red' },

  // Reserve criticality (HIGH is listed under Priority below)
  CRITICAL: { label: 'Critical', tone: 'red' },
  MEDIUM: { label: 'Medium', tone: 'blue' },
  LOW: { label: 'Low', tone: 'slate' },

  // Asset history events
  ASSET_REGISTERED: { label: 'Asset Registered', tone: 'green' },
  ASSET_UPDATED: { label: 'Asset Updated', tone: 'blue' },
  POOL_RECLASSIFIED: { label: 'Pool Reclassified', tone: 'navy' },
  ASSET_RETIRED: { label: 'Asset Retired', tone: 'slate' },
  MARKED_IN_USE: { label: 'Marked In Use', tone: 'navy' },
  RELEASED_TO_AVAILABLE: { label: 'Released to Available', tone: 'green' },
  RELEASED_FOR_SANITIZATION: { label: 'Released for Sanitization', tone: 'amber' },

  // Usage actions (hospital manager)
  START_USE: { label: 'Start Use', tone: 'navy' },
  RELEASE_AVAILABLE: { label: 'Release Available', tone: 'green' },
  RELEASE_FOR_SANITIZATION: { label: 'Release for Sanitization', tone: 'amber' },

  // Expenses
  ACQUISITION: { label: 'Acquisition', tone: 'navy' },
  CENTRAL_CAPEX: { label: 'Central CAPEX', tone: 'navy' },

  // Pool types (RENTAL_POOL is now active, because rentals are linked to assets)
  FIXED_RESERVE: { label: 'Fixed Reserve', tone: 'navy' },
  INTERNAL_SHARING: { label: 'Internal Sharing', tone: 'teal' },
  RENTAL_POOL: { label: 'Rental Pool', tone: 'blue' },

  // General
  ACTIVE: { label: 'Active', tone: 'green' },
  INACTIVE: { label: 'Inactive', tone: 'slate' },
  PENDING: { label: 'Pending', tone: 'amber' },
  APPROVED: { label: 'Approved', tone: 'green' },
  PARTIALLY_APPROVED: { label: 'Partially Approved', tone: 'teal' },
  REJECTED: { label: 'Rejected', tone: 'red' },
  CANCELLED: { label: 'Cancelled', tone: 'slate' },
  COMPLETED: { label: 'Completed', tone: 'green' },

  // Priority
  URGENT: { label: 'Urgent', tone: 'red' },
  HIGH: { label: 'High', tone: 'amber' },
  NORMAL: { label: 'Normal', tone: 'blue' },

  // Notification severity (URGENT is above)
  INFO: { label: 'Info', tone: 'blue' },
  WARNING: { label: 'Warning', tone: 'amber' },

  // Renter KYC
  VERIFIED: { label: 'Verified', tone: 'green' },

  // ---------- Phase 3: internal sharing workflow (docs/phase-3-api-contract.md section 1) ----------
  // Values already listed above are reused: PENDING, APPROVED, PARTIALLY_APPROVED, REJECTED, CANCELLED,
  // COMPLETED, IN_TRANSIT, URGENT, HIGH, NORMAL, GOOD, DAMAGED, LOST.

  // Request status
  AWAITING_AVAILABILITY: { label: 'Awaiting Availability', tone: 'amber' },

  // Allocation status
  PENDING_DISPATCH: { label: 'Pending Dispatch', tone: 'amber' },
  DELIVERED_PENDING_RECEIPT: { label: 'Delivered – Pending Receipt', tone: 'teal' },
  EXCEPTION: { label: 'Exception', tone: 'red' },

  // Transfer status
  PENDING_LOGISTICS: { label: 'Pending Logistics', tone: 'amber' },
  PICKUP_SCHEDULED: { label: 'Pickup Scheduled', tone: 'blue' },
  DELIVERED: { label: 'Delivered', tone: 'teal' },
  RECEIVED: { label: 'Received', tone: 'green' },

  // Transfer exception type (LOST and DAMAGED are listed above)
  DELAYED: { label: 'Delayed', tone: 'amber' },
  OTHER: { label: 'Other', tone: 'slate' },

  // Request decision
  ALLOCATE: { label: 'Allocate', tone: 'green' },
  REJECT: { label: 'Reject', tone: 'red' },
  AWAIT_AVAILABILITY: { label: 'Await Availability', tone: 'amber' },

  // Asset history events added in Phase 3
  ASSET_RESERVED: { label: 'Reserved for Allocation', tone: 'blue' },
  ALLOCATION_CANCELLED: { label: 'Allocation Cancelled', tone: 'slate' },
  TRANSFER_DISPATCHED: { label: 'Transfer Dispatched', tone: 'teal' },
  TRANSFER_DELIVERED: { label: 'Transfer Delivered', tone: 'teal' },
  TRANSFER_RECEIVED: { label: 'Transfer Received', tone: 'green' },
  TRANSFER_REJECTED: { label: 'Transfer Rejected', tone: 'red' },
  TRANSFER_EXCEPTION: { label: 'Transfer Exception', tone: 'red' },

  // Expenses added in Phase 3
  TRANSPORTATION: { label: 'Transportation', tone: 'teal' },
  LOGISTICS_SHARED: { label: 'Logistics Shared', tone: 'teal' },

  // ---------- Phase 4: maintenance & sanitization (docs/phase-4-api-contract.md) ----------
  // Values already listed above are reused: CLEARED, IN_PROGRESS, SCHEDULED, REQUIRED, VALID, DUE_SOON, EXPIRED,
  // PENDING, PASSED, FAILED, COMPLETED, EXCELLENT, GOOD, NEEDS_REPAIR, MAINTENANCE.

  // Maintenance type
  PREVENTIVE: { label: 'Preventive', tone: 'blue' },
  CORRECTIVE: { label: 'Corrective', tone: 'amber' },

  // Ticket status (IN_PROGRESS and COMPLETED are above)
  OPEN: { label: 'Open', tone: 'red' },

  // Who / what raised a ticket or a sanitization request
  HOSPITAL_MANAGER: { label: 'Hospital Manager', tone: 'navy' },
  RENTER: { label: 'External Renter', tone: 'blue' },
  POST_RETURN: { label: 'Post-Return', tone: 'teal' },
  POST_USE: { label: 'Post-Use Release', tone: 'teal' },
  RECEIPT_REJECTED: { label: 'Receipt Rejected', tone: 'red' },
  AUTO_SCHEDULER: { label: 'Auto-Scheduler', tone: 'slate' },

  // Asset history events added in Phase 4
  BIOMED_MAINTENANCE: { label: 'Biomedical Maintenance', tone: 'amber' },
  BIOMED_CALIBRATION: { label: 'Biomedical Calibration', tone: 'blue' },
  BIOMED_INSPECTION: { label: 'Safety Inspection', tone: 'navy' },
  SANITIZATION_CERTIFIED: { label: 'Sanitization Certified', tone: 'green' },

  // Expenses added in Phase 4 (MAINTENANCE is listed with the operational statuses)
  CENTRAL_BIOMED: { label: 'Central Biomedical', tone: 'amber' },

  // ---------- Phase 5: rental marketplace (docs/phase-5-api-contract.md section 1) ----------
  // Values already listed above are reused: AVAILABLE, RESERVED, RENTED, PENDING, APPROVED, REJECTED, CANCELLED.

  // Catalog status
  RETURN_IN_PROGRESS: { label: 'Return In Progress', tone: 'amber' },
  UNAVAILABLE: { label: 'Unavailable', tone: 'slate' },

  // Rental status
  AWAITING_DISPATCH: { label: 'Awaiting Dispatch', tone: 'amber' },

  // Display-only states of a catalog item (true/false fields, see CATALOG_DISPLAY_STATES in rental.js)
  PUBLISHED: { label: 'Published', tone: 'teal' },
  UNPUBLISHED: { label: 'Not Published', tone: 'slate' },
  BOOKABLE: { label: 'Bookable', tone: 'green' },
  NOT_BOOKABLE: { label: 'Not Bookable', tone: 'red' },

  // ---------- Phase 6: rental operations (docs/phase-6-api-contract.md section 1) ----------
  // Values already listed above are reused: ACTIVE, PENDING, APPROVED, REJECTED, CANCELLED, COMPLETED, AVAILABLE,
  // IN_TRANSIT, DELIVERED, URGENT, HIGH, NORMAL, CRITICAL, MEDIUM, LOW.

  // Rental status (prototype texts: "Dispatched (In Transit)", "Returned (Maint & Clean)")
  DISPATCHED: { label: 'Dispatched (In Transit)', tone: 'teal' },
  RETURN_REQUESTED: { label: 'Return Requested', tone: 'amber' },
  RETURN_IN_TRANSIT: { label: 'Return In Transit', tone: 'teal' },
  RETURNED_TO_HOSPITAL: { label: 'Returned to Hospital', tone: 'blue' },
  RETURNED_PENDING_CHECKS: { label: 'Returned (Maint & Clean)', tone: 'amber' },
  RETURNED: { label: 'Returned', tone: 'slate' },

  // Rental request status
  RECALLED: { label: 'Recalled & Terminated', tone: 'red' },

  // Return status (RETURN_REQUESTED and RETURNED are above)
  PICKUP_IN_TRANSIT: { label: 'Pickup In Transit', tone: 'teal' },
  DELIVERED_TO_HOSPITAL: { label: 'Delivered to Hospital (Needs Receipt)', tone: 'blue' },
  PENDING_CHECKS: { label: 'Pending Maint & Sanitization', tone: 'amber' },

  // Return type
  CUSTOMER_REQUEST: { label: 'Customer Return', tone: 'blue' },
  HOSPITAL_RECALL: { label: 'Hospital Recall', tone: 'red' },
  AUTO_DUE_DATE: { label: 'Due Date Return', tone: 'slate' },

  // Logistics job type
  RENTAL_DELIVERY: { label: 'Delivery', tone: 'blue' },
  RETURN_PICKUP: { label: 'Return Pickup', tone: 'navy' },

  // Logistics job status
  PENDING_ASSIGNMENT: { label: 'Pending Assignment', tone: 'amber' },
  ASSIGNED: { label: 'Assigned', tone: 'teal' },

  // Delivery stage (IN_TRANSIT and DELIVERED are above)
  PACKED: { label: 'Packed', tone: 'slate' },
  SHIPPED: { label: 'Shipped', tone: 'blue' },
  REACHED_DESTINATION: { label: 'Reached Destination', tone: 'amber' },

  // Delivery personnel status (AVAILABLE is above)
  BUSY: { label: 'Busy', tone: 'amber' },
  OFF_DUTY: { label: 'Off Duty', tone: 'slate' },

  // Display-only OTP states of a delivery (see OTP_DISPLAY_STATES in logistics.js)
  OTP_VERIFIED: { label: 'OTP Verified', tone: 'teal' },
  OTP_PENDING: { label: 'Pending Verification', tone: 'amber' },
  OTP_LOCKED: { label: 'OTP Locked', tone: 'red' },

  // ---------- Phase 7: support tickets and scheduled jobs (docs/phase-7-api-contract.md sections 1 and 4) ----------
  // Values already listed above are reused: OPEN, IN_PROGRESS, URGENT, HIGH, NORMAL, LOW, OTHER, RENTER,
  // SCHEDULED, FAILED.

  // Support ticket category
  OTP_ISSUE: { label: 'OTP Issue', tone: 'red' },
  DELAY: { label: 'Delay', tone: 'amber' },
  DAMAGE: { label: 'Damage', tone: 'red' },
  ADDRESS_ISSUE: { label: 'Address Issue', tone: 'blue' },

  // Support ticket status (OPEN and IN_PROGRESS are above)
  RESOLVED: { label: 'Resolved', tone: 'green' },

  // Who raised a support ticket (RENTER is above)
  LOGISTICS: { label: 'Logistics Team', tone: 'teal' },
  SYSTEM: { label: 'System (Auto)', tone: 'slate' },

  // Scheduled job runs: status (FAILED is above) and trigger type (SCHEDULED is above)
  SUCCESS: { label: 'Success', tone: 'green' },
  MANUAL: { label: 'Manual Run', tone: 'navy' },
  JOB_ENABLED: { label: 'Enabled', tone: 'green' },
  JOB_DISABLED: { label: 'Disabled', tone: 'slate' },
};

// The status values sent to the backend for hospitals, roles and users.
export const RECORD_STATUS = {
  ACTIVE: 'ACTIVE',
  INACTIVE: 'INACTIVE',
};

// Options for a "Status" dropdown (Roles form).
export const RECORD_STATUS_OPTIONS = [RECORD_STATUS.ACTIVE, RECORD_STATUS.INACTIVE];

// Returns the opposite status: ACTIVE -> INACTIVE, INACTIVE -> ACTIVE.
export function getToggledStatus(currentStatus) {
  if (currentStatus === RECORD_STATUS.ACTIVE) {
    return RECORD_STATUS.INACTIVE;
  }
  return RECORD_STATUS.ACTIVE;
}

// Text of the Activate / Deactivate button for a row with this status.
export function getToggleStatusLabel(currentStatus) {
  if (currentStatus === RECORD_STATUS.ACTIVE) {
    return 'Deactivate';
  }
  return 'Activate';
}

// Returns the friendly label of a status (for toasts and text).
export function getStatusLabel(status) {
  const display = STATUS_DISPLAY[status];
  if (display) {
    return display.label;
  }
  return status;
}

// Used when the backend sends a status we have not listed yet.
export const UNKNOWN_STATUS_TONE = 'slate';
