// Form rules shared by the frontend checks.
// They match the backend rules in docs/phase-1-api-contract.md,
// so the user sees the mistake before the request is even sent.
// (The backend checks again; the backend is always the final judge.)

export const MIN_PASSWORD_LENGTH = 6;
export const MIN_NAME_LENGTH = 2;
export const MIN_ADDRESS_LENGTH = 5;
export const MIN_LOGIN_ID_LENGTH = 3;

// Email rule (docs/phase-8-validation-and-eureka.md): name@domain.ext, at most 120 characters.
// The same regex is used by the backend (common-lib ValidationConstants).
export const EMAIL_PATTERN = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
export const EMAIL_MAX_LENGTH = 120;
export const EMAIL_MESSAGE = 'Enter a valid email address (e.g., name@hospital.org).';

// Phone rule: an Indian mobile number = exactly 10 digits, first digit 6, 7, 8 or 9.
// Phones are stored as the 10 digits only; the screen shows them as "+91 98480 10002".
export const PHONE_LENGTH = 10;
export const PHONE_PATTERN = /^[6-9][0-9]{9}$/;
export const PHONE_MESSAGE = 'Enter a valid 10-digit mobile number starting with 6, 7, 8 or 9.';
export const PHONE_HINT = '10 digits, starts with 6, 7, 8 or 9 (no +91).';
export const PHONE_PLACEHOLDER = 'e.g., 9848010002';
export const PHONE_COUNTRY_CODE = '+91';
// "98480 10002": the first group of digits shown before the space.
export const PHONE_DISPLAY_FIRST_GROUP = 5;

// Longest text the database columns accept (see the V1__create_tables.sql files).
export const FULL_NAME_MAX_LENGTH = 120;
export const ADDRESS_MAX_LENGTH = 300;
export const CITY_MAX_LENGTH = 100;
// The renter profile city column is shorter than the hospital one.
export const RENTER_CITY_MAX_LENGTH = 80;
export const STATE_MAX_LENGTH = 100;
export const ORGANIZATION_NAME_MAX_LENGTH = 150;
export const ORGANIZATION_TYPE_MAX_LENGTH = 60;
export const HOSPITAL_NAME_MAX_LENGTH = 150;
export const HOSPITAL_CODE_MAX_LENGTH = 20;
export const ISSUE_MAX_LENGTH = 200;
export const REASON_MAX_LENGTH = 500;
export const NOTES_MAX_LENGTH = 1000;
export const ROLE_DESCRIPTION_MAX_LENGTH = 500;
export const DISPLAY_NAME_MAX_LENGTH = 150;
export const TAG_MAX_LENGTH = 80;
export const ROLE_NAME_MAX_LENGTH = 100;
export const LOCATION_LABEL_MAX_LENGTH = 150;
export const VEHICLE_NUMBER_MAX_LENGTH = 30;
export const VEHICLE_DETAILS_MAX_LENGTH = 200;
export const PASSWORD_MAX_LENGTH = 100;

// The three equipment pool ratios (in percent) must add up to this.
export const POOL_RATIO_TOTAL = 100;

// Smallest allowed calibration warning window, in days.
export const MIN_CALIBRATION_WARNING_DAYS = 1;
