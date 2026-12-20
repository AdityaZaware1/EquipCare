// Small display helpers for rental requests (Phase 5) and rentals (Phase 6).
// The server is always the judge: these only build PREVIEWS and texts for the screen.

import { RENTAL_REQUEST_STATUSES, RENTAL_STATUS_PROGRESS, RENTAL_TIMELINE_STEPS } from '../constants/rental';
import { getStatusLabel } from '../constants/statuses';

const MILLISECONDS_PER_DAY = 24 * 60 * 60 * 1000;

// "2026-12-20" -> milliseconds at midnight UTC (UTC avoids daylight-saving surprises).
function toUtcMilliseconds(isoDate) {
  const parts = isoDate.split('-');
  return Date.UTC(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
}

// Number of rental days, counting BOTH the start and the end date (same rule as rental-service):
// 2026-12-20 → 2026-12-22 = 3 days. Returns 0 when a date is missing or the end is before the start.
export function countRentalDays(startDate, endDate) {
  if (!startDate || !endDate) {
    return 0;
  }
  const difference = toUtcMilliseconds(endDate) - toUtcMilliseconds(startDate);
  if (difference < 0) {
    return 0;
  }
  return Math.round(difference / MILLISECONDS_PER_DAY) + 1;
}

// Preview only: days × daily rate. The real cost is calculated by the server.
export function estimateRentalCost(numberOfDays, dailyRate) {
  return numberOfDays * Number(dailyRate || 0);
}

// "2026-12-20 → 2026-12-29"
export function formatRentalPeriod(startDate, endDate) {
  return startDate + ' → ' + endDate;
}

// Label of the middle "decision" step of the timeline.
function getDecisionLabel(status) {
  if (status === RENTAL_REQUEST_STATUSES.PENDING) {
    return 'Hospital Decision';
  }
  return getStatusLabel(status);
}

// Builds the 3 steps shown by <TimelineStepper> on the request details page:
// Submitted → Decision → Awaiting Dispatch.
// After approval the last step is highlighted as "current" (dispatch itself comes in Phase 6).
export function buildRentalRequestTimeline(request) {
  const isDecided = request.status !== RENTAL_REQUEST_STATUSES.PENDING;

  let decisionTime = request.decidedAt;
  if (!decisionTime && isDecided) {
    decisionTime = request.updatedAt;
  }

  return [
    { step: 'SUBMITTED', label: 'Submitted', done: true, at: request.createdAt },
    { step: 'DECISION', label: getDecisionLabel(request.status), done: isDecided, at: decisionTime },
    { step: 'AWAITING_DISPATCH', label: 'Awaiting Dispatch', done: false, at: null },
  ];
}

// Builds the 5 steps shown by <TimelineStepper> on the rental details page:
// Approved → Dispatched → Active → Return Requested → Returned (how many are done depends on the rental status).
export function buildRentalTimeline(rental) {
  const doneCount = RENTAL_STATUS_PROGRESS[rental.status] || 0;
  const stepList = [];
  for (let index = 0; index < RENTAL_TIMELINE_STEPS.length; index++) {
    const timelineStep = RENTAL_TIMELINE_STEPS[index];
    stepList.push({ step: timelineStep.step, label: timelineStep.label, done: index < doneCount, at: null });
  }
  return stepList;
}

// The delivery leg of one type (JOB_TYPES.RENTAL_DELIVERY or RETURN_PICKUP) from GET /deliveries/by-rental, or null.
// A rental has at most one leg of each type, so the first match is the right one.
export function findDeliveryLeg(deliveryList, jobType) {
  for (const delivery of deliveryList) {
    if (delivery.jobType === jobType) {
      return delivery;
    }
  }
  return null;
}

// True when the rental's end date is today or already past (the prototype then showed "Recall Overdue").
export function isRentalDue(endDate, todayIsoDate) {
  return Boolean(endDate) && endDate <= todayIsoDate;
}
