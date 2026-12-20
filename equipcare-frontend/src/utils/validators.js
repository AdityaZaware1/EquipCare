// Small form-check functions, ported from EquipCare_Updated/shared/validation.js.
// Each function returns an error message, or '' (empty text) when the value is fine.

import {
  EMAIL_MAX_LENGTH,
  EMAIL_MESSAGE,
  EMAIL_PATTERN,
  MIN_PASSWORD_LENGTH,
  PHONE_MESSAGE,
  PHONE_PATTERN,
} from '../constants/validationRules';
import { getTodayIsoDate } from './format';

// Removes spaces at the start and end. Works for null/undefined too.
function cleanText(value) {
  if (value === null || value === undefined) {
    return '';
  }
  return String(value).trim();
}

export function validateRequired(value, fieldLabel) {
  if (cleanText(value) === '') {
    return fieldLabel + ' is required.';
  }
  return '';
}

export function validateRequiredText(value, fieldLabel, minimumLength) {
  const text = cleanText(value);
  if (text === '') {
    return fieldLabel + ' is required.';
  }
  if (text.length < minimumLength) {
    return fieldLabel + ' must be at least ' + minimumLength + ' characters.';
  }
  return '';
}

// Required email: must match EMAIL_PATTERN and be at most EMAIL_MAX_LENGTH characters.
export function validateEmail(value) {
  const email = cleanText(value);
  if (email === '') {
    return 'Email address is required.';
  }
  if (email.length > EMAIL_MAX_LENGTH || !EMAIL_PATTERN.test(email)) {
    return EMAIL_MESSAGE;
  }
  return '';
}

// Required phone: exactly 10 digits starting with 6, 7, 8 or 9 (PHONE_PATTERN).
export function validatePhone(value) {
  const phone = cleanText(value);
  if (phone === '') {
    return 'Phone number is required.';
  }
  if (!PHONE_PATTERN.test(phone)) {
    return PHONE_MESSAGE;
  }
  return '';
}

export function validatePassword(value) {
  if (!value || value.length < MIN_PASSWORD_LENGTH) {
    return 'Password must be at least ' + MIN_PASSWORD_LENGTH + ' characters.';
  }
  return '';
}

// Checks a whole number between a minimum and (optionally) a maximum.
export function validateWholeNumber(value, fieldLabel, minimum, maximum) {
  const text = cleanText(value);
  if (text === '') {
    return fieldLabel + ' is required.';
  }
  const number = Number(text);
  if (!Number.isInteger(number)) {
    return fieldLabel + ' must be a whole number.';
  }
  if (number < minimum) {
    return fieldLabel + ' must be at least ' + minimum + '.';
  }
  if (maximum !== undefined && number > maximum) {
    return fieldLabel + ' must be at most ' + maximum + '.';
  }
  return '';
}

// Checks a required number (decimals allowed, for example a cost) of at least "minimum".
export function validateNumberAtLeast(value, fieldLabel, minimum) {
  const text = cleanText(value);
  if (text === '') {
    return fieldLabel + ' is required.';
  }
  const number = Number(text);
  if (Number.isNaN(number)) {
    return fieldLabel + ' must be a number.';
  }
  if (number < minimum) {
    return fieldLabel + ' must be at least ' + minimum + '.';
  }
  return '';
}

// Checks an optional phone number: empty is fine, otherwise it must follow the same rule as validatePhone.
export function validateOptionalPhone(value) {
  if (cleanText(value) === '') {
    return '';
  }
  return validatePhone(value);
}

// Required "YYYY-MM-DD" date that must be today or later (for example a rental start or a preferred date).
// "YYYY-MM-DD" texts sort like dates, so a simple text comparison is enough.
export function validateDateNotInPast(value, fieldLabel) {
  const dateText = cleanText(value);
  if (dateText === '') {
    return fieldLabel + ' is required.';
  }
  if (dateText < getTodayIsoDate()) {
    return fieldLabel + ' cannot be in the past.';
  }
  return '';
}

// True when an errors object (for example { email: 'Email is required.' }) has no messages.
export function hasNoErrors(errors) {
  for (const fieldName in errors) {
    if (errors[fieldName]) {
      return false;
    }
  }
  return true;
}

// Returns the CSS class for an input: red border when there is an error.
export function getInputClass(errorMessage) {
  if (errorMessage) {
    return 'input-invalid';
  }
  return '';
}
