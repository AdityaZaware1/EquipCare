// Toast text after a maintenance / calibration / inspection outcome was saved.
// Shared by the maintenance queue, calibration and inspection pages.

import { TOAST_TYPES } from '../../constants/uiSettings';
import { CALIBRATION_RESULTS, INSPECTION_RESULTS, MAINTENANCE_OUTCOMES, RECORD_TYPES } from '../../constants/maintenance';
import { getStatusLabel } from '../../constants/statuses';

function showMaintenanceToast(showToast, record) {
  const message = 'Maintenance ' + record.maintenanceId + ' recorded for ' + record.assetId + ' (' + getStatusLabel(record.outcomeStatus) + ').';
  if (record.outcomeStatus === MAINTENANCE_OUTCOMES.CLEARED) {
    showToast(message);
    return;
  }
  showToast(message, TOAST_TYPES.WARN);
}

function showCalibrationToast(showToast, record) {
  if (record.resultStatus === CALIBRATION_RESULTS.EXPIRED) {
    showToast(record.assetId + ' flagged calibration EXPIRED and blocked from allocation.', TOAST_TYPES.WARN);
    return;
  }
  const certificateText = record.certificateNo ? ' (' + record.certificateNo + ')' : '';
  showToast('Calibration ' + getStatusLabel(record.resultStatus) + certificateText + ' recorded for ' + record.assetId + '.');
}

function showInspectionToast(showToast, record) {
  if (record.result === INSPECTION_RESULTS.FAILED) {
    showToast('Safety inspection FAILED — ' + record.assetId + ' quarantined.', TOAST_TYPES.WARN);
    return;
  }
  showToast('Safety inspection ' + getStatusLabel(record.result) + ' for ' + record.assetId + '.');
}

// record = the saved record from the API, recordType = one of RECORD_TYPES.
export function showOutcomeToast(showToast, record, recordType) {
  if (recordType === RECORD_TYPES.MAINTENANCE) {
    showMaintenanceToast(showToast, record);
  } else if (recordType === RECORD_TYPES.CALIBRATION) {
    showCalibrationToast(showToast, record);
  } else {
    showInspectionToast(showToast, record);
  }
}
