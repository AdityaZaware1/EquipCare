import { Link } from 'react-router-dom';
import StatusBadge from '../../components/common/StatusBadge';
import NotBookableReasons from '../../components/domain/NotBookableReasons';
import { buildCatalogItemPath } from '../../constants/menus';
import { getRentalCategoryIcon, getRentalCategoryLabel } from '../../constants/rental';
import { getStatusLabel } from '../../constants/statuses';
import { formatCurrency, formatDate } from '../../utils/format';

/**
 * One equipment card in the renter catalog grid.
 * Ported from EquipCare_Updated/external-renter/catalog-preview.html (the "equipment-card" markup).
 *
 * Props:
 *   catalogItem     -> a CatalogItemResponse
 *   isAddingToCart  -> true while the "Add to Cart" call for this card is running
 *   onShowReadiness -> called with the item when "Readiness & Certificates" is clicked
 *   onAddToCart     -> called with the item when "+ Add to Cart" is clicked
 */
function CatalogItemCard({ catalogItem, isAddingToCart, onShowReadiness, onAddToCart }) {
  // The cart button: locked when the item cannot be booked, "In Cart" when it is already there.
  function renderCartButton() {
    if (!catalogItem.bookable) {
      return <button type="button" className="btn btn-secondary btn-xs" disabled>Locked</button>;
    }
    if (catalogItem.inCart) {
      return <button type="button" className="btn btn-secondary btn-xs" disabled>✓ In Cart</button>;
    }
    return (
      <button type="button" className="btn btn-secondary btn-xs" disabled={isAddingToCart} onClick={() => onAddToCart(catalogItem)}>
        + Add to Cart
      </button>
    );
  }

  return (
    <article className="equipment-card">
      <div>
        <div className="equipment-thumb catalog-card-thumb" aria-hidden="true">{getRentalCategoryIcon(catalogItem.rentalCategory)}</div>

        <div className="catalog-card-title-row">
          <strong className="catalog-card-name">{catalogItem.displayName}</strong>
          <div className="catalog-card-badges">
            <StatusBadge status={catalogItem.condition} />
            <StatusBadge status={catalogItem.catalogStatus} />
          </div>
        </div>

        <div className="small-text muted-text catalog-card-facts">
          <span>
            <strong>ID:</strong> <span className="mono">{catalogItem.catalogItemId}</span> • <strong>Hospital:</strong> {catalogItem.hospitalName}
          </span>
          <span>
            <strong>Category:</strong> {getRentalCategoryLabel(catalogItem.rentalCategory)} • <strong>Model:</strong> {catalogItem.manufacturer} {catalogItem.modelName}
          </span>
          <span>
            <strong>Sanitization:</strong> {getStatusLabel(catalogItem.sanitizationStatus)} ({formatDate(catalogItem.lastSanitizedDate)})
          </span>
          <span>
            <strong>Next Calibration:</strong> {formatDate(catalogItem.nextCalibrationDate)} • <strong>Min:</strong> {catalogItem.minRentalDays} days
          </span>
          <span className="catalog-card-rate">
            {formatCurrency(catalogItem.dailyRate)} / Day
          </span>
          {catalogItem.tag && <span className="catalog-card-tag">{catalogItem.tag}</span>}
        </div>

        <NotBookableReasons catalogItem={catalogItem} />
      </div>

      <div>
        <div className="catalog-card-actions">
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => onShowReadiness(catalogItem)}>
            Readiness &amp; Certificates
          </button>
          {renderCartButton()}
        </div>

        <Link to={buildCatalogItemPath(catalogItem.catalogItemId)}
          className={catalogItem.bookable ? 'btn btn-primary btn-sm btn-block catalog-card-main-btn' : 'btn btn-secondary btn-sm btn-block catalog-card-main-btn'}>
          {catalogItem.bookable ? 'Request Rental' : 'View Details'}
        </Link>
      </div>
    </article>
  );
}

export default CatalogItemCard;
