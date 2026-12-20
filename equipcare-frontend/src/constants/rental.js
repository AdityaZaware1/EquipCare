// Values and option lists for the rental marketplace (Phase 5) and rental operations (Phase 6).
// The enum values match the Java enums in rental-service (docs/phase-5-api-contract.md section 1
// and docs/phase-6-api-contract.md section 1),
// so never type them by hand in a component: import them from here.
// The text shown to the user for each status is in statuses.js (STATUS_DISPLAY).

import { ASSET_CONDITIONS } from './inventory';

// ---------- Enums ----------

export const CATALOG_STATUSES = {
  AVAILABLE: 'AVAILABLE',
  RESERVED: 'RESERVED',
  RENTED: 'RENTED',
  RETURN_IN_PROGRESS: 'RETURN_IN_PROGRESS',
  UNAVAILABLE: 'UNAVAILABLE',
};

export const RENTAL_REQUEST_STATUSES = {
  PENDING: 'PENDING',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
  CANCELLED: 'CANCELLED',
  RECALLED: 'RECALLED',
};

export const RENTAL_STATUSES = {
  AWAITING_DISPATCH: 'AWAITING_DISPATCH',
  DISPATCHED: 'DISPATCHED',
  ACTIVE: 'ACTIVE',
  RETURN_REQUESTED: 'RETURN_REQUESTED',
  RETURN_IN_TRANSIT: 'RETURN_IN_TRANSIT',
  RETURNED_TO_HOSPITAL: 'RETURNED_TO_HOSPITAL',
  RETURNED_PENDING_CHECKS: 'RETURNED_PENDING_CHECKS',
  RETURNED: 'RETURNED',
};

export const EXTENSION_STATUSES = {
  PENDING: 'PENDING',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
  CANCELLED: 'CANCELLED',
};

export const RETURN_TYPES = {
  CUSTOMER_REQUEST: 'CUSTOMER_REQUEST',
  HOSPITAL_RECALL: 'HOSPITAL_RECALL',
  AUTO_DUE_DATE: 'AUTO_DUE_DATE',
};

export const RETURN_STATUSES = {
  RETURN_REQUESTED: 'RETURN_REQUESTED',
  PICKUP_IN_TRANSIT: 'PICKUP_IN_TRANSIT',
  DELIVERED_TO_HOSPITAL: 'DELIVERED_TO_HOSPITAL',
  PENDING_CHECKS: 'PENDING_CHECKS',
  RETURNED: 'RETURNED',
};

export const RECALL_URGENCIES = {
  CRITICAL: 'CRITICAL',
  HIGH: 'HIGH',
  MEDIUM: 'MEDIUM',
  LOW: 'LOW',
};

export const RENTAL_CATEGORIES = {
  IMAGING: 'IMAGING',
  RESPIRATORY: 'RESPIRATORY',
  DIAGNOSTIC: 'DIAGNOSTIC',
  MOBILITY: 'MOBILITY',
  PATIENT_CARE: 'PATIENT_CARE',
  THERAPY: 'THERAPY',
  MONITORING: 'MONITORING',
};

// ---------- How a rental category is shown ----------

// Text for each category (renters see these in filters and on the cards).
export const RENTAL_CATEGORY_LABELS = {
  [RENTAL_CATEGORIES.IMAGING]: 'Imaging',
  [RENTAL_CATEGORIES.RESPIRATORY]: 'Respiratory',
  [RENTAL_CATEGORIES.DIAGNOSTIC]: 'Diagnostic',
  [RENTAL_CATEGORIES.MOBILITY]: 'Mobility',
  [RENTAL_CATEGORIES.PATIENT_CARE]: 'Patient Care',
  [RENTAL_CATEGORIES.THERAPY]: 'Therapy',
  [RENTAL_CATEGORIES.MONITORING]: 'Monitoring',
};

// Small picture on the equipment cards. The prototype used Bootstrap Icons; we use plain emoji
// so no icon library is needed.
export const RENTAL_CATEGORY_ICONS = {
  [RENTAL_CATEGORIES.IMAGING]: '🩻',
  [RENTAL_CATEGORIES.RESPIRATORY]: '🫁',
  [RENTAL_CATEGORIES.DIAGNOSTIC]: '📈',
  [RENTAL_CATEGORIES.MOBILITY]: '♿',
  [RENTAL_CATEGORIES.PATIENT_CARE]: '🛏️',
  [RENTAL_CATEGORIES.THERAPY]: '💧',
  [RENTAL_CATEGORIES.MONITORING]: '❤️',
};

// Shown when the backend sends a category we do not know yet.
export const DEFAULT_RENTAL_CATEGORY_ICON = '🩺';

export const RENTAL_CATEGORY_OPTIONS = Object.values(RENTAL_CATEGORIES);

export function getRentalCategoryLabel(category) {
  return RENTAL_CATEGORY_LABELS[category] || category;
}

export function getRentalCategoryIcon(category) {
  return RENTAL_CATEGORY_ICONS[category] || DEFAULT_RENTAL_CATEGORY_ICON;
}

// ---------- Display-only states for true/false fields (labels and colours are in statuses.js) ----------

export const CATALOG_DISPLAY_STATES = {
  PUBLISHED: 'PUBLISHED',
  UNPUBLISHED: 'UNPUBLISHED',
  BOOKABLE: 'BOOKABLE',
  NOT_BOOKABLE: 'NOT_BOOKABLE',
};

export function getPublishState(catalogItem) {
  if (catalogItem.published) {
    return CATALOG_DISPLAY_STATES.PUBLISHED;
  }
  return CATALOG_DISPLAY_STATES.UNPUBLISHED;
}

export function getBookableState(catalogItem) {
  if (catalogItem.bookable) {
    return CATALOG_DISPLAY_STATES.BOOKABLE;
  }
  return CATALOG_DISPLAY_STATES.NOT_BOOKABLE;
}

// ---------- Groups of statuses (only used to decide which buttons to SHOW; the server checks again) ----------

// A renter may cancel, and a hospital manager may decide, only while the request is pending.
export const CANCELLABLE_RENTAL_REQUEST_STATUSES = [RENTAL_REQUEST_STATUSES.PENDING];
export const DECIDABLE_RENTAL_REQUEST_STATUSES = [RENTAL_REQUEST_STATUSES.PENDING];

// The request is finished without a rental (the timeline stops at the decision step).
export const STOPPED_RENTAL_REQUEST_STATUSES = [RENTAL_REQUEST_STATUSES.REJECTED, RENTAL_REQUEST_STATUSES.CANCELLED];

// The hospital can unpublish an item only while nobody has booked it.
export const UNPUBLISHABLE_CATALOG_STATUSES = [CATALOG_STATUSES.AVAILABLE];

export const RENTAL_REQUEST_STATUS_OPTIONS = Object.values(RENTAL_REQUEST_STATUSES);

export const RENTAL_STATUS_OPTIONS = Object.values(RENTAL_STATUSES);

// A renter may raise a maintenance ticket or a sanitization request only for an ACTIVE rental
// (docs/phase-6-api-contract.md section 6). Extend / Return / Recall use the server's can* flags instead.
export const RENTER_CARE_RENTAL_STATUSES = [RENTAL_STATUSES.ACTIVE];

// The renter may cancel an extension only while the hospital has not decided yet.
export const CANCELLABLE_EXTENSION_STATUSES = [EXTENSION_STATUSES.PENDING];
export const DECIDABLE_EXTENSION_STATUSES = [EXTENSION_STATUSES.PENDING];

// Returns grouped by the tabs of the hospital Returns page.
export const INCOMING_RETURN_STATUSES = [
  RETURN_STATUSES.RETURN_REQUESTED,
  RETURN_STATUSES.PICKUP_IN_TRANSIT,
  RETURN_STATUSES.DELIVERED_TO_HOSPITAL,
];
export const IN_CHECKS_RETURN_STATUSES = [RETURN_STATUSES.PENDING_CHECKS];
export const FINISHED_RETURN_STATUSES = [RETURN_STATUSES.RETURNED];

// ---------- The rental timeline (renter details page) ----------

// The 5 steps: Approved → Dispatched → Active → Return Requested → Returned.
export const RENTAL_TIMELINE_STEPS = [
  { step: 'APPROVED', label: 'Approved' },
  { step: 'DISPATCHED', label: 'Dispatched' },
  { step: 'ACTIVE', label: 'Active' },
  { step: 'RETURN_REQUESTED', label: 'Return Requested' },
  { step: 'RETURNED', label: 'Returned' },
];

// How many timeline steps are done for each rental status.
export const RENTAL_STATUS_PROGRESS = {
  [RENTAL_STATUSES.AWAITING_DISPATCH]: 1,
  [RENTAL_STATUSES.DISPATCHED]: 2,
  [RENTAL_STATUSES.ACTIVE]: 3,
  [RENTAL_STATUSES.RETURN_REQUESTED]: 4,
  [RENTAL_STATUSES.RETURN_IN_TRANSIT]: 4,
  [RENTAL_STATUSES.RETURNED_TO_HOSPITAL]: 4,
  [RENTAL_STATUSES.RETURNED_PENDING_CHECKS]: 4,
  [RENTAL_STATUSES.RETURNED]: 5,
};

// ---------- Option lists for the Phase 6 forms (texts from the prototype) ----------

// "Return Type" on the renter's return form. It is written in front of the reason, as the prototype did
// (the API only knows CUSTOMER_REQUEST for a renter's return).
export const RENTER_RETURN_TYPE_OPTIONS = ['Normal Return', 'Early Return'];

// "Recall Reason" choices (hospital-manager/rental-history.html).
export const RECALL_REASON_OPTIONS = [
  'Emergency ICU Surge Requirement',
  'Safety / Calibration Recall',
  'Biomedical Maintenance Required',
  'Sub-Hospital Emergency Transfer',
];

// "Urgency Level" choices. CRITICAL / HIGH make the pickup job URGENT on the server.
export const RECALL_URGENCY_OPTIONS = [
  { value: RECALL_URGENCIES.HIGH, label: 'High (Immediate Dispatch Return)' },
  { value: RECALL_URGENCIES.CRITICAL, label: 'Critical (Emergency Recall)' },
  { value: RECALL_URGENCIES.MEDIUM, label: 'Medium (Within 24 Hours)' },
  { value: RECALL_URGENCIES.LOW, label: 'Low (Planned Return)' },
];

// Condition the hospital manager records when a returned unit arrives (confirm receipt).
export const RETURN_RECEIPT_CONDITION_OPTIONS = [
  { value: ASSET_CONDITIONS.EXCELLENT, label: 'Excellent — Like new' },
  { value: ASSET_CONDITIONS.GOOD, label: 'Good — No visible damage' },
  { value: ASSET_CONDITIONS.NEEDS_REPAIR, label: 'Needs Repair — Fault noticed' },
  { value: ASSET_CONDITIONS.DAMAGED, label: 'Damaged — Physical damage' },
];

// "Sanitization Reason" choices for a renter (external-renter/raise-sanitization.html).
export const RENTER_SANITIZATION_REASON_OPTIONS = [
  'Post-Patient Isolation Deep Sanitization',
  'Periodic Hygiene & Bio-Safety Cycle',
  'Pre-Return Sanitization Clearance',
];

// ---------- Form defaults and limits (must match rental-service application.yml) ----------

// app.rental.max-days
export const MAX_RENTAL_DAYS = 90;

// app.rental.max-pending-per-renter (only shown as a hint)
export const MAX_PENDING_REQUESTS_PER_RENTER = 5;

// Rental terms limits (catalog_item table checks).
export const MIN_DAILY_RATE = 0.01;
export const MIN_SECURITY_DEPOSIT = 0;
export const MIN_RENTAL_DAYS = 1;

// Request form defaults: start tomorrow, for this many days (same as the prototype: 10 days).
export const DEFAULT_START_OFFSET_DAYS = 1;
export const DEFAULT_RENTAL_DAYS = 10;

// Extension form default: extend by this many days (same as the prototype).
export const DEFAULT_EXTENSION_DAYS = 5;
export const MIN_EXTENSION_DAYS = 1;

// Return form default: pickup tomorrow (same as the prototype).
export const DEFAULT_RETURN_PICKUP_OFFSET_DAYS = 1;

// Feedback stars on a completed maintenance ticket (maintenance-service accepts 1–5).
export const MIN_FEEDBACK_RATING = 1;
export const MAX_FEEDBACK_RATING = 5;
export const DEFAULT_FEEDBACK_RATING = 5;

// Catalog page: equipment cards per page (same as the prototype).
export const CATALOG_CARDS_PER_PAGE = 6;

// Suggestions for the "Organization Type" box on the renter profile (free text on the server).
export const ORGANIZATION_TYPE_SUGGESTIONS = [
  'Clinic',
  'Diagnostic Center',
  'Nursing Home',
  'Home Care Provider',
  'Hospital',
  'Individual',
];
