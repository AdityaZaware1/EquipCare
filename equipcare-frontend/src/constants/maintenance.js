// Values and option lists for maintenance, calibration, inspection, tickets, sanitization and readiness (Phase 4).
// The enum values match the Java enums in maintenance-service / inventory-service (docs/phase-4-api-contract.md),
// so never type them by hand in a component: import them from here.
// The text shown to the user for each value is in statuses.js (STATUS_DISPLAY).

import { ASSET_CONDITIONS, OPERATIONAL_STATUSES } from './inventory';

// ---------- Enums ----------

// The three kinds of biomedical work that can be recorded on an asset (tabs of the "Record outcome" window).
export const RECORD_TYPES = {
  MAINTENANCE: 'MAINTENANCE',
  CALIBRATION: 'CALIBRATION',
  INSPECTION: 'INSPECTION',
};

export const MAINTENANCE_TYPES = {
  PREVENTIVE: 'PREVENTIVE',
  CORRECTIVE: 'CORRECTIVE',
};

export const MAINTENANCE_OUTCOMES = {
  CLEARED: 'CLEARED',
  IN_PROGRESS: 'IN_PROGRESS',
  SCHEDULED: 'SCHEDULED',
  REQUIRED: 'REQUIRED',
};

export const CALIBRATION_RESULTS = {
  VALID: 'VALID',
  DUE_SOON: 'DUE_SOON',
  EXPIRED: 'EXPIRED',
  PENDING: 'PENDING',
};

export const INSPECTION_RESULTS = {
  PASSED: 'PASSED',
  FAILED: 'FAILED',
  PENDING: 'PENDING',
};

export const TICKET_STATUSES = {
  OPEN: 'OPEN',
  IN_PROGRESS: 'IN_PROGRESS',
  COMPLETED: 'COMPLETED',
};

export const TICKET_SOURCES = {
  HOSPITAL_MANAGER: 'HOSPITAL_MANAGER',
  RENTER: 'RENTER',
  POST_RETURN: 'POST_RETURN',
  RECEIPT_REJECTED: 'RECEIPT_REJECTED',
  AUTO_SCHEDULER: 'AUTO_SCHEDULER',
};

export const SANITIZATION_REQUEST_STATUSES = {
  PENDING: 'PENDING',
  COMPLETED: 'COMPLETED',
};

export const SANITIZATION_REQUEST_SOURCES = {
  HOSPITAL_MANAGER: 'HOSPITAL_MANAGER',
  RENTER: 'RENTER',
  POST_USE: 'POST_USE',
  POST_RETURN: 'POST_RETURN',
  AUTO_SCHEDULER: 'AUTO_SCHEDULER',
};

// Values of GET /api/inventory/readiness?filter= (empty = all non-retired assets).
export const READINESS_FILTERS = {
  ALL: '',
  BLOCKED: 'BLOCKED',
  MAINTENANCE_DUE: 'MAINTENANCE_DUE',
  CALIBRATION_OVERDUE: 'CALIBRATION_OVERDUE',
  CALIBRATION_DUE_SOON: 'CALIBRATION_DUE_SOON',
  INSPECTION_PENDING: 'INSPECTION_PENDING',
  QUARANTINED: 'QUARANTINED',
  SANITIZATION_PENDING: 'SANITIZATION_PENDING',
  CLEARED: 'CLEARED',
};

// ---------- Groups of values (only used to decide what to SHOW; the server checks again) ----------

// Calibration results that need a certificate number (the server checks this too).
export const CALIBRATION_RESULTS_NEEDING_CERTIFICATE = [CALIBRATION_RESULTS.VALID, CALIBRATION_RESULTS.DUE_SOON];

// Biomedical work cannot be recorded on assets with these statuses (the server answers 400).
export const BIOMED_LOCKED_STATUSES = [OPERATIONAL_STATUSES.IN_TRANSIT, OPERATIONAL_STATUSES.RETIRED, OPERATIONAL_STATUSES.LOST];

// Tickets that are not finished yet.
export const OPEN_TICKET_STATUSES = [TICKET_STATUSES.OPEN, TICKET_STATUSES.IN_PROGRESS];

// ---------- Option lists for dropdowns (texts from the prototype) ----------

export const MAINTENANCE_TYPE_OPTIONS = [
  { value: MAINTENANCE_TYPES.PREVENTIVE, label: 'Preventive — Scheduled service' },
  { value: MAINTENANCE_TYPES.CORRECTIVE, label: 'Corrective — Repair of a fault' },
];

export const MAINTENANCE_OUTCOME_OPTIONS = [
  { value: MAINTENANCE_OUTCOMES.CLEARED, label: 'Maintenance CLEARED (Ready for Clinical Use)' },
  { value: MAINTENANCE_OUTCOMES.IN_PROGRESS, label: 'Maintenance IN_PROGRESS (Hold from Allocation)' },
  { value: MAINTENANCE_OUTCOMES.SCHEDULED, label: 'Maintenance SCHEDULED (Service booked)' },
  { value: MAINTENANCE_OUTCOMES.REQUIRED, label: 'Maintenance REQUIRED (Fault found, blocks asset)' },
];

export const CALIBRATION_RESULT_OPTIONS = [
  { value: CALIBRATION_RESULTS.VALID, label: 'VALID — Within Clinical Tolerance' },
  { value: CALIBRATION_RESULTS.DUE_SOON, label: 'DUE_SOON — Pass, but recalibrate soon' },
  { value: CALIBRATION_RESULTS.EXPIRED, label: 'EXPIRED / FAIL — Out of Tolerance (Locks Asset)' },
  { value: CALIBRATION_RESULTS.PENDING, label: 'PENDING — Calibration not finished' },
];

export const INSPECTION_RESULT_OPTIONS = [
  { value: INSPECTION_RESULTS.PASSED, label: 'PASSED — Safe & Cleared for Allocation' },
  { value: INSPECTION_RESULTS.FAILED, label: 'FAILED — Quarantine & Restrict Asset' },
  { value: INSPECTION_RESULTS.PENDING, label: 'PENDING — Inspection not finished' },
];

// The safety checklist shown in the inspection form. The score sent to the server is the % of ticked items.
export const INSPECTION_CHECKLIST_ITEMS = [
  'Electrical safety, grounding & power cord integrity',
  'Physical chassis, casters, connectors & seals intact',
  'Alarms, backup battery & fail-safe cutoff verified',
];

// Condition chosen when a maintenance ticket is certified.
export const CERTIFIED_CONDITION_OPTIONS = [
  { value: ASSET_CONDITIONS.EXCELLENT, label: 'Excellent — Like new' },
  { value: ASSET_CONDITIONS.GOOD, label: 'Good — Mechanically & Electrically Sound' },
  { value: ASSET_CONDITIONS.NEEDS_REPAIR, label: 'Needs Repair — Holds the asset from use' },
];

// Optional condition recorded by the cleaner ('' = keep the current condition).
export const SANITIZATION_CONDITION_OPTIONS = [
  { value: '', label: 'Keep current condition' },
  { value: ASSET_CONDITIONS.EXCELLENT, label: 'Excellent' },
  { value: ASSET_CONDITIONS.GOOD, label: 'Good' },
  { value: ASSET_CONDITIONS.NEEDS_REPAIR, label: 'Needs Repair' },
  { value: ASSET_CONDITIONS.DAMAGED, label: 'Damaged' },
];

// Disinfection protocols. '' = let the server use its default (app.sanitization.default-protocol).
export const SANITIZATION_PROTOCOL_OPTIONS = [
  { value: '', label: 'Standard protocol (server default)' },
  { value: 'UV-C + Medical Grade Bio-Disinfection (NABH SOP)', label: 'UV-C + Medical Grade Bio-Disinfection (NABH SOP)' },
  { value: 'Hydrogen Peroxide Vapor Sterilization', label: 'Hydrogen Peroxide Vapor Sterilization' },
  { value: 'Autoclave + 70% IPA Surface Wipe', label: 'Autoclave + 70% IPA Surface Wipe' },
];

export const DEFAULT_SANITIZATION_NOTES = 'Bio-safety swab negative. Disinfection cycle completed.';

// "Issue Category" choices when a hospital manager raises a maintenance ticket.
export const TICKET_ISSUE_OPTIONS = [
  'Hardware Malfunction',
  'Calibration Required',
  'Sensor Failure',
  'Display Not Working',
  'Mechanical Wear',
];

// "Sanitization Reason" choices when a hospital manager requests sanitization.
export const SANITIZATION_REASON_OPTIONS = [
  'Post-Patient Isolation Deep Sanitization',
  'Periodic Hygiene & Bio-Safety Cycle',
  'Pre-Transfer Sanitization Clearance',
];

// Filter dropdown of the Calibration Schedule page ('' = all units, shown as the "allLabel" of the FilterBar).
export const CALIBRATION_PAGE_FILTERS = {
  ALL: '',
  NEED_ACTION: 'NEED_ACTION',
  VALID: 'VALID',
  EXPIRED: 'EXPIRED',
};
export const CALIBRATION_PAGE_ALL_LABEL = 'All Calibrated Units';
export const CALIBRATION_PAGE_FILTER_OPTIONS = [
  { value: CALIBRATION_PAGE_FILTERS.NEED_ACTION, label: 'Action Needed (Due / Expired / Pending)' },
  { value: CALIBRATION_PAGE_FILTERS.VALID, label: 'Valid Only' },
  { value: CALIBRATION_PAGE_FILTERS.EXPIRED, label: 'Expired Only' },
];

// Filter dropdown of the Safety Inspections page ('' = all units).
export const INSPECTION_PAGE_FILTERS = {
  ALL: '',
  NEED_ACTION: 'NEED_ACTION',
  PASSED: 'PASSED',
};
export const INSPECTION_PAGE_ALL_LABEL = 'All Inspected Units';
export const INSPECTION_PAGE_FILTER_OPTIONS = [
  { value: INSPECTION_PAGE_FILTERS.NEED_ACTION, label: 'Pending / Failed Only' },
  { value: INSPECTION_PAGE_FILTERS.PASSED, label: 'Passed Only' },
];

// Chips of the readiness page: label + filter value + colour (readiness summary field in "summaryKey").
export const READINESS_CHIPS = [
  { filter: READINESS_FILTERS.ALL, label: 'All Active Units', summaryKey: null, accent: 'navy' },
  { filter: READINESS_FILTERS.BLOCKED, label: 'Safety Blocked', summaryKey: 'blocked', accent: 'red' },
  { filter: READINESS_FILTERS.MAINTENANCE_DUE, label: 'Maintenance Due', summaryKey: 'maintenanceDue', accent: 'amber' },
  { filter: READINESS_FILTERS.CALIBRATION_OVERDUE, label: 'Calibration Overdue', summaryKey: 'calibrationOverdue', accent: 'red' },
  { filter: READINESS_FILTERS.CALIBRATION_DUE_SOON, label: 'Calibration Due Soon', summaryKey: 'calibrationDueSoon', accent: 'amber' },
  { filter: READINESS_FILTERS.INSPECTION_PENDING, label: 'Inspection Pending', summaryKey: 'inspectionPending', accent: 'blue' },
  { filter: READINESS_FILTERS.QUARANTINED, label: 'Quarantined', summaryKey: 'quarantined', accent: 'red' },
  { filter: READINESS_FILTERS.SANITIZATION_PENDING, label: 'Sanitization Pending', summaryKey: 'sanitizationPending', accent: 'amber' },
  { filter: READINESS_FILTERS.CLEARED, label: 'Safety Cleared', summaryKey: 'cleared', accent: 'green' },
];

// ---------- Form defaults and limits ----------

export const MIN_MAINTENANCE_COST = 0;
export const MIN_CHECKLIST_SCORE = 0;
export const MAX_CHECKLIST_SCORE = 100;

// Default "Expected Maintenance Date" of a new ticket = today + this many days (same as the prototype).
export const DEFAULT_TICKET_EXPECTED_DAYS = 2;

// ---------- URL query names ----------

// /inventory/readiness?filter=BLOCKED pre-selects a readiness chip.
export const READINESS_QUERY_PARAM = 'filter';
