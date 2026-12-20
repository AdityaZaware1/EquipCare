// Small helpers that turn form input text into the values the API expects.

// Empty text is sent as null; other text is trimmed.
export function textOrNull(text) {
  if (text === null || text === undefined) {
    return null;
  }
  const cleanText = String(text).trim();
  if (cleanText === '') {
    return null;
  }
  return cleanText;
}

// Empty text is sent as null; other text becomes a number ("160" -> 160).
export function numberOrNull(text) {
  const cleanText = textOrNull(text);
  if (cleanText === null) {
    return null;
  }
  return Number(cleanText);
}

// Keeps only the digits 0-9 of a text: "+91-98480 10002" -> "919848010002".
// Phone inputs call it on every key press, so letters and symbols never appear.
export function keepDigitsOnly(text) {
  if (text === null || text === undefined) {
    return '';
  }
  return String(text).replace(/[^0-9]/g, '');
}

// Cleans an old phone value when an edit form opens, so the user can fix it:
// keeps only digits and drops a leading "91" country code from 12-digit numbers.
export function cleanPhoneForEditing(phoneText) {
  const digits = keepDigitsOnly(phoneText);
  if (digits.length === 12 && digits.startsWith('91')) {
    return digits.slice(2);
  }
  return digits;
}
