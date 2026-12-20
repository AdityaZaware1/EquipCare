import { useEffect, useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import Loader from '../../components/common/Loader';
import * as catalogService from '../../services/catalogService';
import {
  MAX_RENTAL_DAYS,
  MIN_DAILY_RATE,
  MIN_RENTAL_DAYS,
  MIN_SECURITY_DEPOSIT,
  RENTAL_CATEGORY_OPTIONS,
  getRentalCategoryLabel,
} from '../../constants/rental';
import { getStatusLabel } from '../../constants/statuses';
import { textOrNull } from '../../utils/formValues';
import { findById } from '../../utils/lookups';
import { getInputClass, hasNoErrors, validateNumberAtLeast, validateRequired, validateWholeNumber } from '../../utils/validators';
import { DISPLAY_NAME_MAX_LENGTH, NOTES_MAX_LENGTH, TAG_MAX_LENGTH } from '../../constants/validationRules';

// Form values for a new listing (no item) or for editing the terms of an existing item.
function buildFormValues(catalogItem) {
  if (!catalogItem) {
    return {
      assetId: '',
      rentalCategory: '',
      displayName: '',
      dailyRate: '',
      securityDeposit: '',
      minRentalDays: String(MIN_RENTAL_DAYS),
      deliveryAvailable: true,
      tag: '',
      description: '',
    };
  }
  return {
    assetId: catalogItem.assetId,
    rentalCategory: catalogItem.rentalCategory || '',
    displayName: catalogItem.displayName || '',
    dailyRate: String(catalogItem.dailyRate),
    securityDeposit: String(catalogItem.securityDeposit),
    minRentalDays: String(catalogItem.minRentalDays),
    deliveryAvailable: Boolean(catalogItem.deliveryAvailable),
    tag: catalogItem.tag || '',
    description: catalogItem.description || '',
  };
}

function validateForm(formValues, isNewItem) {
  const errors = {};
  if (isNewItem) {
    errors.assetId = validateRequired(formValues.assetId, 'Asset');
  }
  errors.rentalCategory = validateRequired(formValues.rentalCategory, 'Rental category');
  errors.displayName = validateRequired(formValues.displayName, 'Display name');
  errors.dailyRate = validateNumberAtLeast(formValues.dailyRate, 'Daily rate', MIN_DAILY_RATE);
  errors.securityDeposit = validateNumberAtLeast(formValues.securityDeposit, 'Security deposit', MIN_SECURITY_DEPOSIT);
  errors.minRentalDays = validateWholeNumber(formValues.minRentalDays, 'Minimum rental days', MIN_RENTAL_DAYS, MAX_RENTAL_DAYS);
  return errors;
}

// The rental terms sent to the server (same shape for create and update, except assetId).
function buildTerms(formValues) {
  return {
    rentalCategory: formValues.rentalCategory,
    displayName: formValues.displayName.trim(),
    dailyRate: Number(formValues.dailyRate),
    securityDeposit: Number(formValues.securityDeposit),
    minRentalDays: Number(formValues.minRentalDays),
    deliveryAvailable: formValues.deliveryAvailable,
    tag: textOrNull(formValues.tag),
    description: textOrNull(formValues.description),
  };
}

/**
 * "List an Asset" / "Edit Rental Terms" form on the hospital Rental Catalog page (no prototype page).
 * New listing: pick one of the hospital's RENTAL_POOL assets that is not listed yet
 * (GET /api/rental/catalog/publishable-assets), then fill in the rental terms (POST /api/rental/catalog).
 * Editing: only the terms change (PUT /api/rental/catalog/{id}); existing requests keep their price snapshot.
 *
 * Props:
 *   catalogItem -> the item to edit, or null for a new listing
 *   onSaved     -> called with the saved CatalogItemResponse
 *   onCancel    -> called when the user clicks Cancel
 */
function CatalogItemForm({ catalogItem, onSaved, onCancel }) {
  const isNewItem = !catalogItem;

  const [assetList, setAssetList] = useState([]);
  const [isLoadingAssets, setIsLoadingAssets] = useState(isNewItem);
  const [assetsError, setAssetsError] = useState('');

  const [formValues, setFormValues] = useState(buildFormValues(catalogItem));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    if (isNewItem) {
      loadPublishableAssets();
    }
  }, [isNewItem]);

  async function loadPublishableAssets() {
    try {
      setIsLoadingAssets(true);
      setAssetsError('');
      const assets = await catalogService.getPublishableAssets();
      setAssetList(assets);
    } catch (error) {
      setAssetsError(error.message);
    } finally {
      setIsLoadingAssets(false);
    }
  }

  function handleChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
  }

  // Choosing an asset fills an empty display name with the model name (it can still be changed).
  function handleAssetChange(event) {
    const assetId = event.target.value;
    const asset = findById(assetList, 'assetId', assetId);
    let displayName = formValues.displayName;
    if (asset && displayName.trim() === '') {
      displayName = asset.modelName;
    }
    setFormValues({ ...formValues, assetId, displayName });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateForm(formValues, isNewItem);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      let savedItem;
      if (isNewItem) {
        savedItem = await catalogService.createCatalogItem({ assetId: formValues.assetId, ...buildTerms(formValues) });
      } else {
        savedItem = await catalogService.updateCatalogItem(catalogItem.catalogItemId, buildTerms(formValues));
      }
      onSaved(savedItem);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  if (isLoadingAssets) {
    return <Loader text="Loading rental pool assets..." />;
  }

  if (assetsError) {
    return <ErrorMessage message={assetsError} onRetry={loadPublishableAssets} />;
  }

  if (isNewItem && assetList.length === 0) {
    return (
      <div className="form-stack">
        <div className="callout callout-info">
          <span>
            Every Rental Pool asset of your hospital is already listed. The Centralized Inventory Manager can register new
            rental units or reclassify assets into the Rental Pool.
          </span>
        </div>
        <div className="form-actions">
          <button type="button" className="btn btn-secondary" onClick={onCancel}>Close</button>
        </div>
      </div>
    );
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      {isNewItem && (
        <FormField label="Rental Pool Asset" htmlFor="catalog-item-asset" required error={formErrors.assetId}>
          <select id="catalog-item-asset" value={formValues.assetId} onChange={handleAssetChange} className={getInputClass(formErrors.assetId)}>
            <option value="">Select an asset of your hospital...</option>
            {assetList.map((asset) => (
              <option key={asset.assetId} value={asset.assetId}>
                {asset.assetId} — {asset.modelName} ({asset.serialNumber}) • {getStatusLabel(asset.operationalStatus)}
              </option>
            ))}
          </select>
        </FormField>
      )}
      {!isNewItem && (
        <div className="callout callout-info">
          <span>
            Asset <span className="mono">{catalogItem.assetId}</span> ({catalogItem.modelName}, serial {catalogItem.serialNumber}).
            New terms apply to new requests only; existing requests keep their price.
          </span>
        </div>
      )}

      <div className="grid-form-2">
        <FormField label="Display Name" htmlFor="catalog-item-name" required error={formErrors.displayName}>
          <input id="catalog-item-name" name="displayName" type="text" value={formValues.displayName} maxLength={DISPLAY_NAME_MAX_LENGTH} onChange={handleChange}
            className={getInputClass(formErrors.displayName)} />
        </FormField>

        <FormField label="Rental Category" htmlFor="catalog-item-category" required error={formErrors.rentalCategory}>
          <select id="catalog-item-category" name="rentalCategory" value={formValues.rentalCategory} onChange={handleChange}
            className={getInputClass(formErrors.rentalCategory)}>
            <option value="">Select category...</option>
            {RENTAL_CATEGORY_OPTIONS.map((category) => (
              <option key={category} value={category}>{getRentalCategoryLabel(category)}</option>
            ))}
          </select>
        </FormField>
      </div>

      <div className="grid-form-3">
        <FormField label="Daily Rate (₹)" htmlFor="catalog-item-rate" required error={formErrors.dailyRate}>
          <input id="catalog-item-rate" name="dailyRate" type="number" min={MIN_DAILY_RATE} step="0.01" value={formValues.dailyRate}
            onChange={handleChange} className={getInputClass(formErrors.dailyRate)} />
        </FormField>

        <FormField label="Security Deposit (₹)" htmlFor="catalog-item-deposit" required error={formErrors.securityDeposit}>
          <input id="catalog-item-deposit" name="securityDeposit" type="number" min={MIN_SECURITY_DEPOSIT} step="0.01"
            value={formValues.securityDeposit} onChange={handleChange} className={getInputClass(formErrors.securityDeposit)} />
        </FormField>

        <FormField label="Min Rental Days" htmlFor="catalog-item-min-days" required hint={'(max ' + MAX_RENTAL_DAYS + ')'}
          error={formErrors.minRentalDays}>
          <input id="catalog-item-min-days" name="minRentalDays" type="number" min={MIN_RENTAL_DAYS} max={MAX_RENTAL_DAYS}
            value={formValues.minRentalDays} onChange={handleChange} className={getInputClass(formErrors.minRentalDays)} />
        </FormField>
      </div>

      <FormField label="Tag" htmlFor="catalog-item-tag" hint="(optional)" error={formErrors.tag}>
        <input id="catalog-item-tag" name="tag" type="text" value={formValues.tag} maxLength={TAG_MAX_LENGTH} placeholder="e.g., Hospital Grade Equipment"
          onChange={handleChange} />
      </FormField>

      <FormField label="Description" htmlFor="catalog-item-description" hint="(optional)" error={formErrors.description}>
        <textarea id="catalog-item-description" maxLength={NOTES_MAX_LENGTH} name="description" rows="3" value={formValues.description} onChange={handleChange} />
      </FormField>

      <label className="checkbox-row" htmlFor="catalog-item-delivery">
        <input id="catalog-item-delivery" type="checkbox" checked={formValues.deliveryAvailable}
          onChange={(event) => setFormValues({ ...formValues, deliveryAvailable: event.target.checked })} />
        Delivery available (otherwise the renter collects the device)
      </label>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>{isNewItem ? 'List Asset' : 'Save Terms'}</button>
      </div>
    </form>
  );
}

export default CatalogItemForm;
