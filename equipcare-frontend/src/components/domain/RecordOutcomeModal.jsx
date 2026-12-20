import { useState } from 'react';
import Modal from '../common/Modal';
import Tabs from '../common/Tabs';
import AssetSummaryCallout from './AssetSummaryCallout';
import MaintenanceOutcomeForm from './MaintenanceOutcomeForm';
import CalibrationOutcomeForm from './CalibrationOutcomeForm';
import InspectionOutcomeForm from './InspectionOutcomeForm';
import { RECORD_TYPES } from '../../constants/maintenance';
import { getLocationName } from '../../utils/lookups';
import './RecordOutcomeModal.css';

// Tab text and window title for each record type.
const RECORD_TYPE_SETTINGS = {
  [RECORD_TYPES.MAINTENANCE]: { tabLabel: 'Maintenance / Repair', title: 'Biomedical Work & Clearance' },
  [RECORD_TYPES.CALIBRATION]: { tabLabel: 'Calibration Result', title: 'Biomedical Calibration' },
  [RECORD_TYPES.INSPECTION]: { tabLabel: 'Safety Inspection', title: 'Biomedical Safety Inspection' },
};

const ALL_RECORD_TYPES = [RECORD_TYPES.MAINTENANCE, RECORD_TYPES.CALIBRATION, RECORD_TYPES.INSPECTION];

/**
 * The "Record outcome" window of the Maintenance Team, ported from the prototype's biomedical modal
 * (maintenance-queue.js), calibration modal (calibration.js) and inspection modal (inspections.js).
 * Tabs MAINTENANCE / CALIBRATION / INSPECTION each show their own form. With only one record type the tabs are hidden.
 * The server saves the record and updates the asset's readiness.
 *
 * Usage:
 *   <RecordOutcomeModal asset={assetToRecord} hospitalList={hospitalList}
 *     onClose={() => setAssetToRecord(null)} onSaved={handleOutcomeSaved} />
 *   <RecordOutcomeModal asset={asset} recordTypes={[RECORD_TYPES.CALIBRATION]} ... />
 *
 * Props:
 *   asset          -> the AssetResponse to work on (null = window closed)
 *   hospitalList   -> hospitals, to show the location name
 *   recordTypes    -> which tabs to offer (default: all three)
 *   openTicketList -> open tickets of this asset (optional, maintenance tab only)
 *   onClose        -> called when the window is closed
 *   onSaved        -> called with (savedRecord, recordType)
 */
function RecordOutcomeModalContent({ asset, hospitalList, recordTypes, openTicketList, onClose, onSaved }) {
  const [activeType, setActiveType] = useState(recordTypes[0]);

  const tabList = [];
  for (const recordType of recordTypes) {
    tabList.push({ key: recordType, label: RECORD_TYPE_SETTINGS[recordType].tabLabel });
  }

  const formProps = {
    asset,
    onCancel: onClose,
    onSaved: (savedRecord) => onSaved(savedRecord, activeType),
  };

  return (
    <Modal title={RECORD_TYPE_SETTINGS[activeType].title + ' — ' + asset.assetId} isOpen onClose={onClose}>
      <AssetSummaryCallout assetId={asset.assetId} equipmentName={asset.equipmentName} serialNumber={asset.serialNumber}
        locationName={getLocationName(hospitalList, asset.currentHospitalId)} />

      {tabList.length > 1 && (
        <Tabs tabList={tabList} activeKey={activeType} onChange={setActiveType} className="record-outcome-tabs" />
      )}

      {activeType === RECORD_TYPES.MAINTENANCE && <MaintenanceOutcomeForm {...formProps} openTicketList={openTicketList} />}
      {activeType === RECORD_TYPES.CALIBRATION && <CalibrationOutcomeForm {...formProps} />}
      {activeType === RECORD_TYPES.INSPECTION && <InspectionOutcomeForm {...formProps} />}
    </Modal>
  );
}

// key={asset.assetId} gives every asset a fresh window (first tab, empty fields).
function RecordOutcomeModal({ asset, hospitalList, recordTypes = ALL_RECORD_TYPES, openTicketList = [], onClose, onSaved }) {
  if (!asset) {
    return null;
  }
  return (
    <RecordOutcomeModalContent key={asset.assetId} asset={asset} hospitalList={hospitalList} recordTypes={recordTypes}
      openTicketList={openTicketList} onClose={onClose} onSaved={onSaved} />
  );
}

export default RecordOutcomeModal;
