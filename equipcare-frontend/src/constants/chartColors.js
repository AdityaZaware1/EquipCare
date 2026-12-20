// Colours used by the small dashboard charts (DonutChart, BarList).
// They are the same colours as the CSS variables in base.css (--green-600, --navy-800 ...).
// SVG needs real colour values, so we keep them here once instead of typing them in every page.

import { OPERATIONAL_STATUSES, POOL_TYPES } from './inventory';

export const CHART_COLORS = {
  GREEN: '#059669',
  BLUE: '#0284c7',
  NAVY: '#0f2942',
  TEAL: '#0d9488',
  AMBER: '#d97706',
  RED: '#dc2626',
  SLATE: '#94a3b8',
  EMPTY: '#e2e8f0',
};

// Operational status groups for the inventory dashboard donut (ported from the prototype dashboard).
export const STATUS_CHART_GROUPS = [
  { label: 'Available', statuses: [OPERATIONAL_STATUSES.AVAILABLE], color: CHART_COLORS.GREEN },
  { label: 'Reserved', statuses: [OPERATIONAL_STATUSES.RESERVED], color: CHART_COLORS.BLUE },
  { label: 'In Use', statuses: [OPERATIONAL_STATUSES.IN_USE], color: CHART_COLORS.NAVY },
  { label: 'In Transit', statuses: [OPERATIONAL_STATUSES.IN_TRANSIT], color: CHART_COLORS.TEAL },
  {
    label: 'Maintenance / Due',
    statuses: [
      OPERATIONAL_STATUSES.MAINTENANCE,
      OPERATIONAL_STATUSES.INSPECTION_PENDING,
      OPERATIONAL_STATUSES.CALIBRATION_DUE,
      OPERATIONAL_STATUSES.SANITIZATION_PENDING,
    ],
    color: CHART_COLORS.AMBER,
  },
  { label: 'Quarantined', statuses: [OPERATIONAL_STATUSES.QUARANTINED], color: CHART_COLORS.RED },
  { label: 'Rented Out', statuses: [OPERATIONAL_STATUSES.RENTED], color: CHART_COLORS.SLATE },
];

// One bar per pool type on the inventory dashboard.
export const POOL_CHART_ITEMS = [
  { label: 'Fixed Reserve', poolType: POOL_TYPES.FIXED_RESERVE, color: CHART_COLORS.NAVY },
  { label: 'Internal Sharing', poolType: POOL_TYPES.INTERNAL_SHARING, color: CHART_COLORS.TEAL },
  { label: 'Rental Pool', poolType: POOL_TYPES.RENTAL_POOL, color: CHART_COLORS.BLUE },
];
