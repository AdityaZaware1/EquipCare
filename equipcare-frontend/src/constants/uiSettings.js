// Small UI timing and size settings, kept in one place.

// How long a toast message stays on screen (milliseconds).
export const TOAST_DURATION_MS = 3500;

// How many recent rows the admin dashboard shows in its small tables.
export const DASHBOARD_RECENT_ROWS = 7;

// How many notifications the bell popover shows.
export const NOTIFICATION_POPOVER_LIMIT = 10;

// Toast types = extra CSS class on the toast (see .toast.error / .toast.warn in base.css).
export const TOAST_TYPES = {
  SUCCESS: 'success',
  ERROR: 'error',
  WARN: 'warn',
};

// Rows per page in the big equipment tables (Equipment Inventory, My Hospital Inventory).
export const ASSET_TABLE_PAGE_SIZE = 10;

// How many alerts the dashboards show.
export const DASHBOARD_ALERT_LIMIT = 6;

// Wait this long after the user stops typing in a search box before asking the server (milliseconds).
export const SEARCH_DELAY_MS = 400;

// How money is shown on screen (for example "₹32,000.00").
export const CURRENCY_CODE = 'INR';
export const CURRENCY_LOCALE = 'en-IN';
