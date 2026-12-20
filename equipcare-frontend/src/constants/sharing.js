// Values and option lists for the internal sharing workflow (Phase 3):
// equipment requests -> allocations -> transfers -> hospital receipt.
// The enum values match the Java enums in inventory-service (docs/phase-3-api-contract.md section 1),
// so never type them by hand in a component: import them from here.
// The text shown to the user for each value is in statuses.js (STATUS_DISPLAY).

// ---------- Enums ----------

export const REQUEST_STATUSES = {
  PENDING: 'PENDING',
  AWAITING_AVAILABILITY: 'AWAITING_AVAILABILITY',
  PARTIALLY_APPROVED: 'PARTIALLY_APPROVED',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
  CANCELLED: 'CANCELLED',
};

export const REQUEST_PRIORITIES = {
  URGENT: 'URGENT',
  HIGH: 'HIGH',
  NORMAL: 'NORMAL',
};

export const ALLOCATION_STATUSES = {
  PENDING_DISPATCH: 'PENDING_DISPATCH',
  IN_TRANSIT: 'IN_TRANSIT',
  DELIVERED_PENDING_RECEIPT: 'DELIVERED_PENDING_RECEIPT',
  COMPLETED: 'COMPLETED',
  CANCELLED: 'CANCELLED',
  EXCEPTION: 'EXCEPTION',
};

export const TRANSFER_STATUSES = {
  PENDING_LOGISTICS: 'PENDING_LOGISTICS',
  PICKUP_SCHEDULED: 'PICKUP_SCHEDULED',
  IN_TRANSIT: 'IN_TRANSIT',
  DELIVERED: 'DELIVERED',
  RECEIVED: 'RECEIVED',
  CANCELLED: 'CANCELLED',
  EXCEPTION: 'EXCEPTION',
};

export const TRANSFER_EXCEPTION_TYPES = {
  LOST: 'LOST',
  DAMAGED: 'DAMAGED',
  DELAYED: 'DELAYED',
  OTHER: 'OTHER',
};

// Used for the logistics "delivery condition" and the hospital "receiving condition".
export const RECEIVING_CONDITIONS = {
  GOOD: 'GOOD',
  DAMAGED: 'DAMAGED',
};

export const REQUEST_DECISIONS = {
  ALLOCATE: 'ALLOCATE',
  REJECT: 'REJECT',
  AWAIT_AVAILABILITY: 'AWAIT_AVAILABILITY',
};

// ---------- Groups of statuses (only used to decide which buttons to SHOW; the server checks again) ----------

// A hospital manager may cancel a request only while it waits for a decision.
export const CANCELLABLE_REQUEST_STATUSES = [REQUEST_STATUSES.PENDING, REQUEST_STATUSES.AWAITING_AVAILABILITY];

// The inventory manager may still decide (allocate / reject / wait) on these requests.
export const DECIDABLE_REQUEST_STATUSES = [
  REQUEST_STATUSES.PENDING,
  REQUEST_STATUSES.AWAITING_AVAILABILITY,
  REQUEST_STATUSES.PARTIALLY_APPROVED,
];

// Requests that are still "open" (not finished).
export const OPEN_REQUEST_STATUSES = DECIDABLE_REQUEST_STATUSES;

// Priorities counted as "critical" on the request KPIs.
export const CRITICAL_PRIORITIES = [REQUEST_PRIORITIES.URGENT, REQUEST_PRIORITIES.HIGH];

// An allocation can only be cancelled before the transfer is dispatched.
export const CANCELLABLE_ALLOCATION_STATUSES = [ALLOCATION_STATUSES.PENDING_DISPATCH];

// Transfer Orders page (logistics): orders waiting for pickup / dispatch.
export const TRANSFER_ORDER_STATUSES = [TRANSFER_STATUSES.PENDING_LOGISTICS, TRANSFER_STATUSES.PICKUP_SCHEDULED];

// In-Transit page (logistics): shipments on the road or delivered but not yet received.
export const IN_TRANSIT_PAGE_STATUSES = [TRANSFER_STATUSES.IN_TRANSIT, TRANSFER_STATUSES.DELIVERED];

// Logistics can report an exception in these transfer statuses.
export const EXCEPTION_ALLOWED_STATUSES = [
  TRANSFER_STATUSES.PICKUP_SCHEDULED,
  TRANSFER_STATUSES.IN_TRANSIT,
  TRANSFER_STATUSES.DELIVERED,
];

// Transfers on their way to the hospital (not delivered yet).
export const ON_THE_WAY_TRANSFER_STATUSES = [
  TRANSFER_STATUSES.PENDING_LOGISTICS,
  TRANSFER_STATUSES.PICKUP_SCHEDULED,
  TRANSFER_STATUSES.IN_TRANSIT,
];

// Transfers that are finished or cancelled (no logistics work left).
export const CLOSED_TRANSFER_STATUSES = [TRANSFER_STATUSES.RECEIVED, TRANSFER_STATUSES.CANCELLED];

// ---------- Option lists for dropdowns ----------

export const REQUEST_STATUS_OPTIONS = Object.values(REQUEST_STATUSES);

// Order in the "Priority" dropdown of the New Request form (most common first, same as the prototype).
export const REQUEST_PRIORITY_OPTIONS = [REQUEST_PRIORITIES.NORMAL, REQUEST_PRIORITIES.HIGH, REQUEST_PRIORITIES.URGENT];

export const ALLOCATION_STATUS_OPTIONS = Object.values(ALLOCATION_STATUSES);

export const TRANSFER_STATUS_OPTIONS = [
  TRANSFER_STATUSES.PENDING_LOGISTICS,
  TRANSFER_STATUSES.PICKUP_SCHEDULED,
  TRANSFER_STATUSES.IN_TRANSIT,
  TRANSFER_STATUSES.DELIVERED,
  TRANSFER_STATUSES.RECEIVED,
  TRANSFER_STATUSES.EXCEPTION,
  TRANSFER_STATUSES.CANCELLED,
];

export const EXCEPTION_TYPE_OPTIONS = [
  { value: TRANSFER_EXCEPTION_TYPES.LOST, label: 'LOST — Missing in transit (investigation)' },
  { value: TRANSFER_EXCEPTION_TYPES.DAMAGED, label: 'DAMAGED — Damaged in transit' },
  { value: TRANSFER_EXCEPTION_TYPES.DELAYED, label: 'DELAYED — Shipment delayed' },
  { value: TRANSFER_EXCEPTION_TYPES.OTHER, label: 'OTHER' },
];

export const DELIVERY_CONDITION_OPTIONS = [
  { value: RECEIVING_CONDITIONS.GOOD, label: 'GOOD — Delivered intact' },
  { value: RECEIVING_CONDITIONS.DAMAGED, label: 'DAMAGED — Visible damage on delivery' },
];

export const RECEIVING_CONDITION_OPTIONS = [
  { value: RECEIVING_CONDITIONS.GOOD, label: 'GOOD — Passed receiving inspection' },
  { value: RECEIVING_CONDITIONS.DAMAGED, label: 'DAMAGED — Failed receiving inspection' },
];

// ---------- Form defaults and limits ----------

// Must match app.request.max-quantity in inventory-service.
export const MIN_REQUEST_QUANTITY = 1;
export const MAX_REQUEST_QUANTITY = 20;
export const DEFAULT_REQUEST_QUANTITY = 1;

// Default "Required By" = today + this many days (same as app.request.default-required-days).
export const DEFAULT_REQUIRED_DAYS = 3;

// Transport cost cannot be negative.
export const MIN_TRANSPORT_COST = 0;

// ---------- URL query names ----------

// /inventory/requests?requestId=REQ-000001 opens the Review & Match window for that request.
// /inventory/requests?status=PENDING and /inventory/transfers?status=DELIVERED pre-select a filter.
export const SHARING_QUERY_PARAMS = {
  REQUEST_ID: 'requestId',
  STATUS: 'status',
};
