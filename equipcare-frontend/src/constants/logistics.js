// Values and option lists for rental logistics (Phase 6): delivery jobs, deliveries with OTP and drivers.
// The enum values match the Java enums in logistics-service (docs/phase-6-api-contract.md section 1),
// so never type them by hand in a component: import them from here.
// The text shown to the user for each value is in statuses.js (STATUS_DISPLAY).

import { getStatusLabel } from './statuses';

// ---------- Enums ----------

export const JOB_TYPES = {
  RENTAL_DELIVERY: 'RENTAL_DELIVERY',
  RETURN_PICKUP: 'RETURN_PICKUP',
};

export const JOB_PRIORITIES = {
  URGENT: 'URGENT',
  HIGH: 'HIGH',
  NORMAL: 'NORMAL',
};

export const JOB_STATUSES = {
  PENDING_ASSIGNMENT: 'PENDING_ASSIGNMENT',
  ASSIGNED: 'ASSIGNED',
  COMPLETED: 'COMPLETED',
  CANCELLED: 'CANCELLED',
};

export const DELIVERY_STAGES = {
  PACKED: 'PACKED',
  SHIPPED: 'SHIPPED',
  IN_TRANSIT: 'IN_TRANSIT',
  REACHED_DESTINATION: 'REACHED_DESTINATION',
  DELIVERED: 'DELIVERED',
};

// The stages in their real order (stage number = position + 1).
export const DELIVERY_STAGE_ORDER = [
  DELIVERY_STAGES.PACKED,
  DELIVERY_STAGES.SHIPPED,
  DELIVERY_STAGES.IN_TRANSIT,
  DELIVERY_STAGES.REACHED_DESTINATION,
  DELIVERY_STAGES.DELIVERED,
];

export const PERSONNEL_STATUSES = {
  AVAILABLE: 'AVAILABLE',
  BUSY: 'BUSY',
  OFF_DUTY: 'OFF_DUTY',
};

// Values of GET /api/logistics/deliveries?status=
export const DELIVERY_LIST_FILTERS = {
  ACTIVE: 'active',
  COMPLETED: 'completed',
};

// Display-only OTP states of a delivery (labels and colours are in statuses.js).
export const OTP_DISPLAY_STATES = {
  VERIFIED: 'OTP_VERIFIED',
  PENDING: 'OTP_PENDING',
  LOCKED: 'OTP_LOCKED',
};

// ---------- Rules used only to decide what to SHOW (the server checks again) ----------

// The OTP has exactly this many digits.
export const OTP_LENGTH = 6;

// app.otp.max-attempts in logistics-service (only shown as a hint; the server counts the tries).
export const OTP_MAX_ATTEMPTS = 5;

// Logistics may type the OTP only at this stage.
export const OTP_ENTRY_STAGE = DELIVERY_STAGES.REACHED_DESTINATION;

// A job can get a driver only while it waits for one.
export const ASSIGNABLE_JOB_STATUSES = [JOB_STATUSES.PENDING_ASSIGNMENT];

// ---------- Form defaults ----------

// "Expected arrival" in the Assign window = tomorrow at 09:00 (same as the prototype).
export const DEFAULT_ARRIVAL_OFFSET_DAYS = 1;
export const DEFAULT_ARRIVAL_TIME = '09:00';

export const DEFAULT_HANDLING_NOTES = 'Handle certified biomedical device with shock-absorbent packaging.';

// ---------- Option lists for the filter bars ----------

function buildOptions(values) {
  return values.map((value) => ({ value, label: getStatusLabel(value) }));
}

export const JOB_TYPE_OPTIONS = buildOptions(Object.values(JOB_TYPES));
export const JOB_STATUS_OPTIONS = buildOptions(Object.values(JOB_STATUSES));
export const JOB_PRIORITY_OPTIONS = buildOptions(Object.values(JOB_PRIORITIES));

// ---------- Small helpers ----------

// The stage after the given one, or null when there is none.
// REACHED_DESTINATION returns null on purpose: DELIVERED is reached only by verifying the OTP.
export function getNextManualStage(stage) {
  const position = DELIVERY_STAGE_ORDER.indexOf(stage);
  const nextStage = DELIVERY_STAGE_ORDER[position + 1];
  if (position < 0 || !nextStage || nextStage === DELIVERY_STAGES.DELIVERED) {
    return null;
  }
  return nextStage;
}

// Which OTP badge to show for a delivery.
export function getOtpDisplayState(delivery) {
  if (delivery.otpVerifiedAt) {
    return OTP_DISPLAY_STATES.VERIFIED;
  }
  if (delivery.otpLocked) {
    return OTP_DISPLAY_STATES.LOCKED;
  }
  return OTP_DISPLAY_STATES.PENDING;
}

// ---------- URL query names ----------

// /logistics/deliveries?delivery=DLV-000001 opens the tracking drawer of that delivery.
export const DELIVERY_QUERY_PARAM = 'delivery';
