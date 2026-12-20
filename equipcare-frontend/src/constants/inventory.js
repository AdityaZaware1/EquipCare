// Values and option lists for the inventory pages (Phase 2).
// The enum values match the Java enums in inventory-service (docs/phase-2-api-contract.md section 2),
// so never type them by hand in a component: import them from here.
// The text shown to the user for each value is in statuses.js (STATUS_DISPLAY).

// ---------- Enums ----------

export const POOL_TYPES = {
  FIXED_RESERVE: 'FIXED_RESERVE',
  INTERNAL_SHARING: 'INTERNAL_SHARING',
  RENTAL_POOL: 'RENTAL_POOL',
};

export const OPERATIONAL_STATUSES = {
  AVAILABLE: 'AVAILABLE',
  RESERVED: 'RESERVED',
  IN_USE: 'IN_USE',
  IN_TRANSIT: 'IN_TRANSIT',
  MAINTENANCE: 'MAINTENANCE',
  INSPECTION_PENDING: 'INSPECTION_PENDING',
  CALIBRATION_DUE: 'CALIBRATION_DUE',
  SANITIZATION_PENDING: 'SANITIZATION_PENDING',
  QUARANTINED: 'QUARANTINED',
  RENTED: 'RENTED',
  RETIRED: 'RETIRED',
  LOST: 'LOST',
};

export const ASSET_CONDITIONS = {
  EXCELLENT: 'EXCELLENT',
  GOOD: 'GOOD',
  NEEDS_REPAIR: 'NEEDS_REPAIR',
  DAMAGED: 'DAMAGED',
  DECOMMISSIONED: 'DECOMMISSIONED',
};

export const CRITICALITY = {
  CRITICAL: 'CRITICAL',
  HIGH: 'HIGH',
  MEDIUM: 'MEDIUM',
  LOW: 'LOW',
};

export const INSPECTION_STATUSES = {
  PASSED: 'PASSED',
  FAILED: 'FAILED',
  PENDING: 'PENDING',
  NOT_REQUIRED: 'NOT_REQUIRED',
};

export const CALIBRATION_STATUSES = {
  VALID: 'VALID',
  DUE_SOON: 'DUE_SOON',
  EXPIRED: 'EXPIRED',
  PENDING: 'PENDING',
  NOT_REQUIRED: 'NOT_REQUIRED',
};

export const SANITIZATION_STATUSES = {
  CERTIFIED_CLEAN: 'CERTIFIED_CLEAN',
  PENDING_SANITIZATION: 'PENDING_SANITIZATION',
};

export const USAGE_ACTIONS = {
  START_USE: 'START_USE',
  RELEASE_AVAILABLE: 'RELEASE_AVAILABLE',
  RELEASE_FOR_SANITIZATION: 'RELEASE_FOR_SANITIZATION',
};

// ---------- Option lists for dropdowns ----------

export const POOL_TYPE_OPTIONS = [POOL_TYPES.FIXED_RESERVE, POOL_TYPES.INTERNAL_SHARING, POOL_TYPES.RENTAL_POOL];

export const OPERATIONAL_STATUS_OPTIONS = Object.values(OPERATIONAL_STATUSES);

export const CONDITION_OPTIONS = Object.values(ASSET_CONDITIONS);

// Conditions the inventory manager can choose when editing an asset (DECOMMISSIONED is set only by "Retire").
export const EDITABLE_CONDITION_OPTIONS = [
  ASSET_CONDITIONS.EXCELLENT,
  ASSET_CONDITIONS.GOOD,
  ASSET_CONDITIONS.NEEDS_REPAIR,
  ASSET_CONDITIONS.DAMAGED,
];

// Conditions in which an asset may be used on a patient (the server checks this for "Mark In Use").
export const USABLE_CONDITIONS = [ASSET_CONDITIONS.EXCELLENT, ASSET_CONDITIONS.GOOD];

// Conditions offered for brand-new equipment on the registration page (same as the prototype).
export const REGISTRATION_CONDITION_OPTIONS = [ASSET_CONDITIONS.EXCELLENT, ASSET_CONDITIONS.GOOD];

export const CRITICALITY_OPTIONS = Object.values(CRITICALITY);

// Initial inspection / calibration choices on the registration page.
export const INITIAL_INSPECTION_OPTIONS = [
  { value: INSPECTION_STATUSES.PENDING, label: 'PENDING (Remains unavailable until cleared)' },
  { value: INSPECTION_STATUSES.PASSED, label: 'PASSED (Pre-verified)' },
];
export const INITIAL_CALIBRATION_OPTIONS = [
  { value: CALIBRATION_STATUSES.VALID, label: 'VALID (Factory calibrated)' },
  { value: CALIBRATION_STATUSES.PENDING, label: 'PENDING (Requires biomedical calibration)' },
];

// The two choices when a hospital manager stops using an asset.
export const RELEASE_OPTIONS = [
  { value: USAGE_ACTIONS.RELEASE_AVAILABLE, label: 'Mark Not In Use / AVAILABLE (Clean & Ready)' },
  { value: USAGE_ACTIONS.RELEASE_FOR_SANITIZATION, label: 'Ended Patient Use — Send to Cleaner for Sanitization' },
];

// Pool cards on the registration page (texts from the prototype).
export const POOL_TYPE_CARDS = [
  {
    value: POOL_TYPES.INTERNAL_SHARING,
    title: 'Internal Sharing Pool',
    description: 'Shareable across branches; respects reserves & safety checks.',
  },
  {
    value: POOL_TYPES.FIXED_RESERVE,
    title: 'Hospital Fixed Reserve',
    description: 'Protected emergency reserve at designated hospital.',
  },
  {
    value: POOL_TYPES.RENTAL_POOL,
    title: 'External Rental Fleet',
    description: 'Assigned to a hospital branch for external rentals; excluded from internal sharing.',
  },
];

// ---------- Special values ----------

// Sent as hospitalId in GET /assets to mean "assets in the central warehouse".
export const CENTRAL_HOSPITAL_FILTER = 'CENTRAL';

// Shown instead of a hospital name when an asset has no hospital (hospitalId = null).
export const CENTRAL_WAREHOUSE_NAME = 'Central Warehouse';
export const CENTRAL_WAREHOUSE_CODE = 'CENTRAL';

// Assets with these statuses are no longer part of the active fleet.
export const OUT_OF_SERVICE_STATUSES = [OPERATIONAL_STATUSES.RETIRED, OPERATIONAL_STATUSES.LOST];

// Names of the URL query values on the Equipment Inventory page,
// for example /inventory/equipment?pool=FIXED_RESERVE&status=AVAILABLE
export const EQUIPMENT_FILTER_PARAMS = {
  SEARCH: 'search',
  CATEGORY: 'category',
  HOSPITAL: 'hospital',
  POOL: 'pool',
  STATUS: 'status',
  CONDITION: 'condition',
};

// Name of the URL query value that picks a tab on the Categories & Models page (?tab=reserves).
export const CATEGORY_PAGE_TAB_PARAM = 'tab';
export const CATEGORY_PAGE_TABS = {
  CATEGORIES: 'categories',
  MODELS: 'models',
  RESERVES: 'reserves',
};

// Alert severity from the dashboard API -> CSS class of .alert-row in base.css.
export const ALERT_SEVERITY_CLASS = {
  URGENT: 'urgent',
  WARNING: 'warning',
  INFO: 'info',
};

// ---------- Form defaults and limits ----------

// Must match app.registration.max-batch-size in inventory-service.
export const MAX_BATCH_SIZE = 100;
export const MIN_BATCH_SIZE = 1;

export const DEFAULT_LOCATION_LABEL = 'Receiving & Acceptance Bay';
export const DEFAULT_SERIAL_PREFIX = 'SN';
// How many letters of the manufacturer name go into the auto-generated serial prefix ("Medtronic" -> "MED").
export const SERIAL_PREFIX_LETTERS = 3;
// Serial numbers are numbered 001, 002 ... (3 digits).
export const SERIAL_NUMBER_DIGITS = 3;

// Defaults for a new category (same as the prototype).
export const DEFAULT_MAINTENANCE_INTERVAL_DAYS = 90;
export const DEFAULT_CALIBRATION_INTERVAL_DAYS = 180;
export const DEFAULT_POOL_SPLIT = { fixed: 50, sharing: 40, rental: 10 };
export const CATEGORY_CODE_MIN_LENGTH = 2;
export const CATEGORY_CODE_MAX_LENGTH = 5;
export const CATEGORY_CODE_PATTERN = /^[A-Za-z]{2,5}$/;

// Defaults for a new model.
export const DEFAULT_LIFESPAN_YEARS = 8;

// Defaults for a new reserve rule.
export const DEFAULT_RESERVE_MIN_QUANTITY = 2;
export const DEFAULT_RESERVE_PERCENTAGE = 50;
export const MIN_INTERVAL_DAYS = 1;
// A category interval of 0 means "this check does not apply to the category".
export const MIN_CATEGORY_INTERVAL_DAYS = 0;
export const MAX_PERCENTAGE = 100;
