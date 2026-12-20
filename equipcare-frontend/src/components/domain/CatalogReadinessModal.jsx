import Modal from '../common/Modal';
import KeyValue from '../common/KeyValue';
import StatusBadge from '../common/StatusBadge';
import NotBookableReasons from './NotBookableReasons';
import { SANITIZATION_STATUSES } from '../../constants/inventory';
import { getBookableState, getRentalCategoryLabel } from '../../constants/rental';
import { formatDate, formatText } from '../../utils/format';

/**
 * "Readiness & Certificates" window for one rental catalog item.
 * Ported from the prototype's certificate modal (EquipCare_Updated/shared/rental-ui.js -> openEquipmentCertificateModal).
 * The prototype showed rental certificate numbers; those no longer exist (docs/phase-5-api-contract.md section 0):
 * every value here comes from the hospital's live inventory record of the device.
 *
 * Usage:
 *   <CatalogReadinessModal catalogItem={selectedItem} onClose={() => setSelectedItem(null)} />
 *
 * Props:
 *   catalogItem -> a CatalogItemResponse (null = closed)
 *   onClose     -> called when the window is closed
 */
function CatalogReadinessModal({ catalogItem, onClose }) {
  if (!catalogItem) {
    return null;
  }

  const isClean = catalogItem.sanitizationStatus === SANITIZATION_STATUSES.CERTIFIED_CLEAN;
  let bannerClass = 'callout callout-warn';
  let bannerText = 'SANITIZATION PENDING';
  if (isClean) {
    bannerClass = 'callout callout-teal';
    bannerText = 'VERIFIED SANITIZATION — CERTIFIED CLEAN';
  }

  return (
    <Modal title={'Readiness & Certificates — ' + catalogItem.displayName + ' (' + catalogItem.catalogItemId + ')'} isOpen onClose={onClose}>
      <div className="form-stack">
        <div className={bannerClass}>
          <span>
            <strong>{bannerText}</strong>
            <div className="small-text">
              {catalogItem.manufacturer} {catalogItem.modelName} • Serial: <span className="mono">{catalogItem.serialNumber}</span>
            </div>
          </span>
          <StatusBadge status={catalogItem.sanitizationStatus} />
        </div>

        <div className="kv-grid">
          <KeyValue label="Last Sanitized">{formatDate(catalogItem.lastSanitizedDate)}</KeyValue>
          <KeyValue label="Equipment Condition"><StatusBadge status={catalogItem.condition} /></KeyValue>
          <KeyValue label="Next Calibration Due">{formatDate(catalogItem.nextCalibrationDate)}</KeyValue>
          <KeyValue label="Next Maintenance Due">{formatDate(catalogItem.nextMaintenanceDate)}</KeyValue>
          <KeyValue label="Asset ID"><span className="mono">{catalogItem.assetId}</span></KeyValue>
          <KeyValue label="Category">{getRentalCategoryLabel(catalogItem.rentalCategory)}</KeyValue>
          <KeyValue label="Owning Hospital">{formatText(catalogItem.hospitalName)}</KeyValue>
          <KeyValue label="Rental Availability"><StatusBadge status={getBookableState(catalogItem)} /></KeyValue>
        </div>

        <NotBookableReasons catalogItem={catalogItem} asCallout />

        <div className="small-text muted-text">
          Readiness is read live from the owning hospital&apos;s inventory record (maintenance, calibration, inspection and
          sanitization by the biomedical and sanitization teams).
        </div>
      </div>
    </Modal>
  );
}

export default CatalogReadinessModal;
