import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import StatusBadge from '../../components/common/StatusBadge';
import InfoField from '../../components/common/InfoField';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import CatalogReadinessModal from '../../components/domain/CatalogReadinessModal';
import NotBookableReasons from '../../components/domain/NotBookableReasons';
import RentalRequestForm from './RentalRequestForm';
import * as catalogService from '../../services/catalogService';
import * as cartService from '../../services/cartService';
import { useToast } from '../../hooks/useToast';
import { RENTER_PATHS, buildRentalRequestPath } from '../../constants/menus';
import { getBookableState, getRentalCategoryIcon, getRentalCategoryLabel } from '../../constants/rental';
import { getStatusLabel } from '../../constants/statuses';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { formatCurrency, formatDate, formatText } from '../../utils/format';
import './EquipmentDetailsPage.css';

/**
 * Equipment Details ("/renter/catalog/:catalogItemId"), ported from EquipCare_Updated/external-renter/equipment-details.html.
 * Shows one catalog item, its readiness, a cost calculator and the rental request form.
 * After a successful request the renter is taken to the request details page.
 */
function EquipmentDetailsPage() {
  const { catalogItemId } = useParams();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [catalogItem, setCatalogItem] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [isReadinessOpen, setIsReadinessOpen] = useState(false);
  const [isAddingToCart, setIsAddingToCart] = useState(false);

  useEffect(() => {
    loadCatalogItem(catalogItemId);
  }, [catalogItemId]);

  async function loadCatalogItem(itemId) {
    try {
      setIsLoading(true);
      setLoadError('');
      const item = await catalogService.getCatalogItemById(itemId);
      setCatalogItem(item);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  async function handleAddToCart() {
    try {
      setIsAddingToCart(true);
      await cartService.addToCart(catalogItem.catalogItemId);
      setCatalogItem({ ...catalogItem, inCart: true });
      showToast(catalogItem.displayName + ' added to your cart.');
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setIsAddingToCart(false);
    }
  }

  function handleRequestSaved(savedRequest) {
    showToast('Request ' + savedRequest.requestId + ' sent to ' + catalogItem.hospitalName + '. The unit is now reserved for you.');
    navigate(buildRentalRequestPath(savedRequest.requestId));
  }

  if (isLoading) {
    return <Loader text="Loading equipment details..." />;
  }

  if (loadError) {
    return (
      <div className="card card-body form-stack">
        <ErrorMessage message={loadError} onRetry={() => loadCatalogItem(catalogItemId)} />
        <div>
          <Link to={RENTER_PATHS.CATALOG} className="btn btn-secondary btn-sm">← Back to Browse</Link>
        </div>
      </div>
    );
  }

  let cartButtonText = '+ Add To Cart';
  if (catalogItem.inCart) {
    cartButtonText = '✓ In Your Cart';
  }

  return (
    <>
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Equipment Information</h2>
          <div className="equipment-details-badges">
            <StatusBadge status={catalogItem.catalogStatus} />
            <StatusBadge status={getBookableState(catalogItem)} />
          </div>
        </div>
        <div className="card-body form-stack">
          <div className="equipment-details-top">
            <div className="equipment-thumb equipment-details-thumb" aria-hidden="true">
              {getRentalCategoryIcon(catalogItem.rentalCategory)}
            </div>
            <div className="grid-2">
              <InfoField label="Equipment Name">{catalogItem.displayName}</InfoField>
              <InfoField label="Catalog ID / Asset ID">
                <span className="mono">{catalogItem.catalogItemId} / {catalogItem.assetId}</span>
              </InfoField>
              <InfoField label="Category">{getRentalCategoryLabel(catalogItem.rentalCategory)} Equipment</InfoField>
              <InfoField label="Availability">{getStatusLabel(catalogItem.catalogStatus)}</InfoField>
              <InfoField label="Manufacturer">{formatText(catalogItem.manufacturer)}</InfoField>
              <InfoField label="Model / Serial">
                {formatText(catalogItem.modelName)} • <span className="mono">{formatText(catalogItem.serialNumber)}</span>
              </InfoField>
              <InfoField label="Owning Hospital">{catalogItem.hospitalName}</InfoField>
              <InfoField label="Rental Cost">{formatCurrency(catalogItem.dailyRate)} / Day</InfoField>
            </div>
          </div>

          <InfoField label="Equipment Description">
            <span className="equipment-details-description">{formatText(catalogItem.description)}</span>
          </InfoField>

          <div className="grid-3">
            <InfoField label="Security Deposit">{formatCurrency(catalogItem.securityDeposit)}</InfoField>
            <InfoField label="Min Rental Period">{catalogItem.minRentalDays} Days</InfoField>
            <InfoField label="Delivery Available">{catalogItem.deliveryAvailable ? 'Yes' : 'Pickup Only'}</InfoField>
          </div>

          <div className="callout callout-teal">
            <span>
              <strong>Verified Readiness (live from the hospital&apos;s inventory):</strong>
              <br />
              <span className="small-text">
                Sanitization: <strong>{getStatusLabel(catalogItem.sanitizationStatus)}</strong> ({formatDate(catalogItem.lastSanitizedDate)}) •
                Next Calibration: <strong>{formatDate(catalogItem.nextCalibrationDate)}</strong> •
                Next Maintenance: <strong>{formatDate(catalogItem.nextMaintenanceDate)}</strong> •
                Condition: <strong>{getStatusLabel(catalogItem.condition)}</strong>
              </span>
            </span>
            <button type="button" className="btn btn-secondary btn-xs" onClick={() => setIsReadinessOpen(true)}>
              Inspect Readiness
            </button>
          </div>

          <NotBookableReasons catalogItem={catalogItem} asCallout />

          <div className="equipment-details-footer">
            <Link to={RENTER_PATHS.CATALOG} className="btn btn-secondary">← Back to Browse</Link>
            {catalogItem.bookable && (
              <button type="button" className="btn btn-secondary" disabled={isAddingToCart || catalogItem.inCart} onClick={handleAddToCart}>
                {cartButtonText}
              </button>
            )}
          </div>
        </div>
      </div>

      {catalogItem.bookable && (
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Submit Rental Request</h2>
              <p className="card-subtitle">Sent directly to the Hospital Manager of {catalogItem.hospitalName}</p>
            </div>
          </div>
          <div className="card-body">
            <RentalRequestForm catalogItem={catalogItem} onSaved={handleRequestSaved} />
          </div>
        </div>
      )}

      {isReadinessOpen && <CatalogReadinessModal catalogItem={catalogItem} onClose={() => setIsReadinessOpen(false)} />}
    </>
  );
}

export default EquipmentDetailsPage;
