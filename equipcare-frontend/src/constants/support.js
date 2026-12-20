// Values and option lists for logistics support tickets (Phase 7).
// The enum values match the Java enums in logistics-service (docs/phase-7-api-contract.md section 4.1),
// so never type them by hand in a component: import them from here.
// The text shown for each value is in statuses.js (STATUS_DISPLAY).

import { getStatusLabel } from './statuses';

// ---------- Enums ----------

export const SUPPORT_CATEGORIES = {
  OTP_ISSUE: 'OTP_ISSUE',
  DELAY: 'DELAY',
  DAMAGE: 'DAMAGE',
  ADDRESS_ISSUE: 'ADDRESS_ISSUE',
  OTHER: 'OTHER',
};

export const SUPPORT_PRIORITIES = {
  URGENT: 'URGENT',
  HIGH: 'HIGH',
  NORMAL: 'NORMAL',
  LOW: 'LOW',
};

export const SUPPORT_STATUSES = {
  OPEN: 'OPEN',
  IN_PROGRESS: 'IN_PROGRESS',
  RESOLVED: 'RESOLVED',
};

export const SUPPORT_SOURCES = {
  LOGISTICS: 'LOGISTICS',
  RENTER: 'RENTER',
  SYSTEM: 'SYSTEM',
};

// ---------- Rules used only to decide what to SHOW (the server checks again) ----------

// An external renter may not pick URGENT (the server answers 400).
export const RENTER_SUPPORT_PRIORITIES = [SUPPORT_PRIORITIES.HIGH, SUPPORT_PRIORITIES.NORMAL, SUPPORT_PRIORITIES.LOW];

// Column sizes of the support_ticket table.
export const SUPPORT_SUBJECT_MAX_LENGTH = 150;
export const SUPPORT_DESCRIPTION_MAX_LENGTH = 1000;
export const SUPPORT_RESOLUTION_MAX_LENGTH = 1000;

// ---------- Form defaults ----------

export const DEFAULT_SUPPORT_CATEGORY = SUPPORT_CATEGORIES.DELAY;
export const DEFAULT_RENTER_SUPPORT_CATEGORY = SUPPORT_CATEGORIES.OTP_ISSUE;
export const DEFAULT_SUPPORT_PRIORITY = SUPPORT_PRIORITIES.NORMAL;

// ---------- Option lists for dropdowns and filter bars ----------

function buildOptions(values) {
  return values.map((value) => ({ value, label: getStatusLabel(value) }));
}

export const SUPPORT_CATEGORY_OPTIONS = buildOptions(Object.values(SUPPORT_CATEGORIES));
export const SUPPORT_PRIORITY_OPTIONS = buildOptions(Object.values(SUPPORT_PRIORITIES));
export const RENTER_SUPPORT_PRIORITY_OPTIONS = buildOptions(RENTER_SUPPORT_PRIORITIES);
export const SUPPORT_STATUS_OPTIONS = buildOptions(Object.values(SUPPORT_STATUSES));

// ---------- URL query names ----------

// /logistics/support?ticket=ST-000001 opens the details drawer of that ticket (used by notification links).
export const SUPPORT_TICKET_QUERY_PARAM = 'ticket';
