// Functions that turn raw values from the backend into nice text for the screen.

import { CURRENCY_CODE, CURRENCY_LOCALE } from '../constants/uiSettings';
import { PHONE_COUNTRY_CODE, PHONE_DISPLAY_FIRST_GROUP, PHONE_PATTERN } from '../constants/validationRules';

// "2026-12-18T10:15:30" -> "2026-12-18 10:15"
export function formatDateTime(isoText) {
  if (!isoText) {
    return '—';
  }
  const withSpace = isoText.replace('T', ' ');
  // Keep "YYYY-MM-DD HH:mm" (the first 16 characters).
  return withSpace.slice(0, 16);
}

// "CENTRALIZED_ORGANIZATION" -> "Centralized Organization"
export function formatCodeAsWords(code) {
  if (!code) {
    return '—';
  }
  const words = code.toLowerCase().split('_');
  const capitalizedWords = [];
  for (const word of words) {
    capitalizedWords.push(word.charAt(0).toUpperCase() + word.slice(1));
  }
  return capitalizedWords.join(' ');
}

// First letter of a name, for the round avatar.
export function getInitial(name) {
  if (!name) {
    return '?';
  }
  return name.charAt(0).toUpperCase();
}

// "2026-12-18T10:15:30" or "2026-12-18" -> "2026-12-18"
export function formatDate(isoText) {
  if (!isoText) {
    return '—';
  }
  // Keep "YYYY-MM-DD" (the first 10 characters).
  return isoText.slice(0, 10);
}

// 32000 -> "₹32,000.00". Empty values show a dash.
export function formatCurrency(amount) {
  if (amount === null || amount === undefined || amount === '') {
    return '—';
  }
  const formatter = new Intl.NumberFormat(CURRENCY_LOCALE, { style: 'currency', currency: CURRENCY_CODE });
  return formatter.format(Number(amount));
}

// Shows "—" for an empty text value.
export function formatText(value) {
  if (value === null || value === undefined || value === '') {
    return '—';
  }
  return value;
}

// "9848010002" -> "+91 98480 10002". Any other value (old data) is shown as it is; empty shows a dash.
// Non-breaking space: keeps "+91 98480 10002" on one line, even in narrow table columns.
const NON_BREAKING_SPACE = '\u00A0';

export function formatPhone(phone) {
  if (phone === null || phone === undefined || phone === '') {
    return '—';
  }
  const phoneText = String(phone);
  if (!PHONE_PATTERN.test(phoneText)) {
    return phoneText;
  }
  const firstGroup = phoneText.slice(0, PHONE_DISPLAY_FIRST_GROUP);
  const secondGroup = phoneText.slice(PHONE_DISPLAY_FIRST_GROUP);
  return PHONE_COUNTRY_CODE + NON_BREAKING_SPACE + firstGroup + NON_BREAKING_SPACE + secondGroup;
}

// true -> "Yes", false -> "No"
export function formatYesNo(value) {
  if (value) {
    return 'Yes';
  }
  return 'No';
}

// Adds a "0" in front of one-digit numbers: 7 -> "07".
function twoDigits(number) {
  return String(number).padStart(2, '0');
}

// Today's date on this computer as "YYYY-MM-DD" (the format of <input type="date">).
export function getTodayIsoDate() {
  const now = new Date();
  return now.getFullYear() + '-' + twoDigits(now.getMonth() + 1) + '-' + twoDigits(now.getDate());
}

// Today's date plus some days, as "YYYY-MM-DD". Example: addDaysToToday(3) -> the date 3 days from now.
export function addDaysToToday(numberOfDays) {
  const date = new Date();
  date.setDate(date.getDate() + numberOfDays);
  return date.getFullYear() + '-' + twoDigits(date.getMonth() + 1) + '-' + twoDigits(date.getDate());
}

// A "YYYY-MM-DD" date plus some days, as "YYYY-MM-DD". Example: addDaysToDate('2026-12-30', 5) -> '2027-01-04'.
// Calculated in UTC so daylight-saving changes never move the date.
export function addDaysToDate(isoDate, numberOfDays) {
  const parts = isoDate.slice(0, 10).split('-');
  const date = new Date(Date.UTC(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2])));
  date.setUTCDate(date.getUTCDate() + numberOfDays);
  return date.getUTCFullYear() + '-' + twoDigits(date.getUTCMonth() + 1) + '-' + twoDigits(date.getUTCDate());
}

// The current date and time as "YYYYMMDDHHmm", used to make auto-generated serial numbers unique.
export function getCompactTimestamp() {
  const now = new Date();
  return (
    String(now.getFullYear()) +
    twoDigits(now.getMonth() + 1) +
    twoDigits(now.getDate()) +
    twoDigits(now.getHours()) +
    twoDigits(now.getMinutes())
  );
}
