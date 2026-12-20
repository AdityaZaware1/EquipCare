// Plain helper functions for the Add / Bulk Registration page (AddEquipmentPage.jsx).
// They have no React code, so they are easy to read and test on their own.

import {
  ASSET_CONDITIONS,
  CALIBRATION_STATUSES,
  DEFAULT_LOCATION_LABEL,
  DEFAULT_SERIAL_PREFIX,
  INSPECTION_STATUSES,
  MAX_BATCH_SIZE,
  MIN_BATCH_SIZE,
  MIN_INTERVAL_DAYS,
  POOL_TYPES,
  SERIAL_NUMBER_DIGITS,
  SERIAL_PREFIX_LETTERS,
} from '../../constants/inventory';
import { findById } from '../../utils/lookups';
import { getCompactTimestamp, getTodayIsoDate } from '../../utils/format';
import { validateRequired, validateWholeNumber } from '../../utils/validators';

// ---------- Starting values ----------

export function buildInitialFormValues() {
  return {
    modelId: '',
    quantity: String(MIN_BATCH_SIZE),
    poolType: POOL_TYPES.INTERNAL_SHARING,
    hospitalId: '',
    locationLabel: DEFAULT_LOCATION_LABEL,
    purchaseDate: getTodayIsoDate(),
    purchaseCost: '',
    supplierName: '',
    warrantyExpiryDate: '',
    invoiceReference: '',
    maintenanceRequired: true,
    maintenanceIntervalDays: '',
    calibrationRequired: true,
    calibrationIntervalDays: '',
    inspectionRequired: true,
    initialInspectionStatus: INSPECTION_STATUSES.PENDING,
    initialCalibrationStatus: CALIBRATION_STATUSES.PENDING,
    serialPrefix: DEFAULT_SERIAL_PREFIX,
  };
}

// One row of the "serial numbers" table.
export function buildEmptyUnit() {
  return { serialNumber: '', condition: ASSET_CONDITIONS.EXCELLENT };
}

// Makes the unit list exactly "newCount" long. Existing rows (and what the user typed) are kept.
export function resizeUnitList(unitList, newCount) {
  const resizedList = [];
  for (let index = 0; index < newCount; index++) {
    if (index < unitList.length) {
      resizedList.push(unitList[index]);
    } else {
      resizedList.push(buildEmptyUnit());
    }
  }
  return resizedList;
}

// Keeps a typed quantity inside 1..MAX_BATCH_SIZE. Returns null when the text is not a whole number.
export function toValidQuantity(quantityText) {
  const quantity = Number(quantityText);
  if (quantityText.trim() === '' || !Number.isInteger(quantity)) {
    return null;
  }
  if (quantity < MIN_BATCH_SIZE) {
    return MIN_BATCH_SIZE;
  }
  if (quantity > MAX_BATCH_SIZE) {
    return MAX_BATCH_SIZE;
  }
  return quantity;
}

// ---------- Model defaults ----------

function numberToText(value) {
  if (value === null || value === undefined) {
    return '';
  }
  return String(value);
}

// "Medtronic" -> "SN-MED"
export function buildSerialPrefix(manufacturer) {
  if (!manufacturer) {
    return DEFAULT_SERIAL_PREFIX;
  }
  const lettersOnly = manufacturer.replace(/[^A-Za-z]/g, '');
  return DEFAULT_SERIAL_PREFIX + '-' + lettersOnly.slice(0, SERIAL_PREFIX_LETTERS).toUpperCase();
}

// When a model is picked: copy its default intervals, the category's "applicable" flags, and a serial prefix.
export function applyModelDefaults(formValues, model, categoryList) {
  const newValues = {
    ...formValues,
    modelId: model.modelId,
    maintenanceIntervalDays: numberToText(model.defaultMaintenanceIntervalDays),
    calibrationIntervalDays: numberToText(model.defaultCalibrationIntervalDays),
    serialPrefix: buildSerialPrefix(model.manufacturer),
  };
  const category = findById(categoryList, 'categoryId', model.categoryId);
  if (category) {
    newValues.maintenanceRequired = category.maintenanceApplicable;
    newValues.calibrationRequired = category.calibrationApplicable;
  }
  return newValues;
}

// ---------- Serial number helpers ----------

// Fills every EMPTY serial with "<prefix>-<date+time>-001", "-002" ... Typed serials are kept.
export function fillEmptySerials(unitList, prefix) {
  const cleanPrefix = prefix.trim() || DEFAULT_SERIAL_PREFIX;
  const timestamp = getCompactTimestamp();
  const filledList = [];
  for (let index = 0; index < unitList.length; index++) {
    const unit = unitList[index];
    if (unit.serialNumber.trim() !== '') {
      filledList.push(unit);
    } else {
      const runningNumber = String(index + 1).padStart(SERIAL_NUMBER_DIGITS, '0');
      filledList.push({ ...unit, serialNumber: cleanPrefix + '-' + timestamp + '-' + runningNumber });
    }
  }
  return filledList;
}

// "SN-1, SN-2\nSN-3" -> ['SN-1', 'SN-2', 'SN-3'] (split on new lines, commas and semicolons).
export function parseSerialList(pastedText) {
  const pieces = pastedText.split(/[\n,;]+/);
  const serialList = [];
  for (const piece of pieces) {
    const serial = piece.trim();
    if (serial !== '') {
      serialList.push(serial);
    }
  }
  return serialList;
}

// Builds the unit rows from a pasted list. Conditions already chosen for the first rows are kept.
export function buildUnitsFromSerials(serialList, oldUnitList) {
  const unitList = [];
  for (let index = 0; index < serialList.length; index++) {
    let condition = ASSET_CONDITIONS.EXCELLENT;
    if (index < oldUnitList.length) {
      condition = oldUnitList[index].condition;
    }
    unitList.push({ serialNumber: serialList[index], condition });
  }
  return unitList;
}

// ---------- Validation and request ----------

// Position (1, 2, 3 ...) of the first unit without a serial number, or 0 when all have one.
function findFirstEmptySerial(unitList) {
  for (let index = 0; index < unitList.length; index++) {
    if (unitList[index].serialNumber.trim() === '') {
      return index + 1;
    }
  }
  return 0;
}

function validateOptionalCost(costText) {
  if (costText.trim() === '') {
    return '';
  }
  if (Number.isNaN(Number(costText)) || Number(costText) < 0) {
    return 'Purchase cost must be 0 or more.';
  }
  return '';
}

// Purchase date is optional, but a device cannot be bought in the future.
function validateOptionalPurchaseDate(purchaseDate) {
  if (!purchaseDate) {
    return '';
  }
  if (purchaseDate > getTodayIsoDate()) {
    return 'Purchase date cannot be in the future.';
  }
  return '';
}

// Warranty expiry is optional, but it cannot end before the device was bought.
function validateOptionalWarrantyDate(warrantyExpiryDate, purchaseDate) {
  if (!warrantyExpiryDate || !purchaseDate) {
    return '';
  }
  if (warrantyExpiryDate < purchaseDate) {
    return 'Warranty expiry cannot be before the purchase date.';
  }
  return '';
}

// Interval is only checked when that check is required; empty = the server uses the model default.
function validateOptionalInterval(isRequired, intervalText, fieldLabel) {
  if (!isRequired || intervalText.trim() === '') {
    return '';
  }
  return validateWholeNumber(intervalText, fieldLabel, MIN_INTERVAL_DAYS);
}

// Quick checks before sending. The server checks everything again (and is the final judge).
export function validateRegistration(formValues, unitList) {
  let hospitalError = '';
  if (formValues.poolType === POOL_TYPES.FIXED_RESERVE) {
    hospitalError = validateRequired(formValues.hospitalId, 'Hospital');
  }

  let serialError = '';
  const firstEmptySerial = findFirstEmptySerial(unitList);
  if (firstEmptySerial > 0) {
    serialError = 'Every unit needs a serial number (unit ' + firstEmptySerial + ' is empty).';
  }

  return {
    modelId: validateRequired(formValues.modelId, 'Equipment model'),
    quantity: validateWholeNumber(formValues.quantity, 'Quantity', MIN_BATCH_SIZE, MAX_BATCH_SIZE),
    hospitalId: hospitalError,
    locationLabel: validateRequired(formValues.locationLabel, 'Physical bay / room label'),
    purchaseCost: validateOptionalCost(formValues.purchaseCost),
    purchaseDate: validateOptionalPurchaseDate(formValues.purchaseDate),
    warrantyExpiryDate: validateOptionalWarrantyDate(formValues.warrantyExpiryDate, formValues.purchaseDate),
    maintenanceIntervalDays: validateOptionalInterval(formValues.maintenanceRequired, formValues.maintenanceIntervalDays, 'Maintenance interval'),
    calibrationIntervalDays: validateOptionalInterval(formValues.calibrationRequired, formValues.calibrationIntervalDays, 'Calibration interval'),
    serialNumbers: serialError,
  };
}

function textOrNull(text) {
  const cleanText = text.trim();
  if (cleanText === '') {
    return null;
  }
  return cleanText;
}

function numberOrNull(text) {
  if (text.trim() === '') {
    return null;
  }
  return Number(text);
}

// Interval to send: null when the check is not required or left empty (then the server uses the model default).
function intervalOrNull(isRequired, intervalText) {
  if (!isRequired) {
    return null;
  }
  return numberOrNull(intervalText);
}

// The JSON body for POST /api/inventory/assets/batch (RegisterAssetsRequest).
export function buildRegistrationRequest(formValues, unitList) {
  const serialNumbers = [];
  const conditions = [];
  for (const unit of unitList) {
    serialNumbers.push(unit.serialNumber.trim());
    conditions.push(unit.condition);
  }

  let initialInspectionStatus = INSPECTION_STATUSES.NOT_REQUIRED;
  if (formValues.inspectionRequired) {
    initialInspectionStatus = formValues.initialInspectionStatus;
  }
  let initialCalibrationStatus = CALIBRATION_STATUSES.NOT_REQUIRED;
  if (formValues.calibrationRequired) {
    initialCalibrationStatus = formValues.initialCalibrationStatus;
  }

  return {
    modelId: formValues.modelId,
    quantity: unitList.length,
    poolType: formValues.poolType,
    hospitalId: textOrNull(formValues.hospitalId),
    locationLabel: formValues.locationLabel.trim(),
    serialNumbers,
    conditions,
    purchaseDate: textOrNull(formValues.purchaseDate),
    purchaseCost: numberOrNull(formValues.purchaseCost),
    supplierName: textOrNull(formValues.supplierName),
    warrantyExpiryDate: textOrNull(formValues.warrantyExpiryDate),
    invoiceReference: textOrNull(formValues.invoiceReference),
    maintenanceRequired: formValues.maintenanceRequired,
    calibrationRequired: formValues.calibrationRequired,
    inspectionRequired: formValues.inspectionRequired,
    maintenanceIntervalDays: intervalOrNull(formValues.maintenanceRequired, formValues.maintenanceIntervalDays),
    calibrationIntervalDays: intervalOrNull(formValues.calibrationRequired, formValues.calibrationIntervalDays),
    initialInspectionStatus,
    initialCalibrationStatus,
  };
}
