import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import CatalogReadinessModal from '../../components/domain/CatalogReadinessModal';
import NotBookableReasons from '../../components/domain/NotBookableReasons';
import CatalogItemForm from './CatalogItemForm';
import * as catalogService from '../../services/catalogService';
import * as rentalDashboardService from '../../services/rentalDashboardService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { UNPUBLISHABLE_CATALOG_STATUSES, getBookableState, getPublishState, getRentalCategoryLabel } from '../../constants/rental';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { formatCurrency } from '../../utils/format';
import './HospitalRentalCatalogPage.css';

/**
 * Rental Catalog ("/hospital/rental-catalog"), new in Phase 5 (no prototype page).
 * The hospital manager lists Rental Pool assets of their hospital for external renters, sets the rental terms,
 * and publishes / unpublishes them. "Bookable" and its reasons come from the server (live inventory readiness).
 */
function HospitalRentalCatalogPage() {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [summary, setSummary] = useState(null);
  const [catalogList, setCatalogList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [isNewListingOpen, setIsNewListingOpen] = useState(false);
  const [itemToEdit, setItemToEdit] = useState(null);
  const [readinessItem, setReadinessItem] = useState(null);
  const [busyItemId, setBusyItemId] = useState(null);

  useEffect(() => {
    loadPage(user.hospitalId);
  }, [user.hospitalId]);

  // Only the items of the manager's own hospital (the server also returns published items of other hospitals otherwise).
  async function loadPage(hospitalId) {
    try {
      setIsLoading(true);
      setLoadError('');
      const [hospitalSummary, catalogItems] = await Promise.all([
        rentalDashboardService.getHospitalRentalSummary(),
        catalogService.getCatalog({ hospitalId }),
      ]);
      setSummary(hospitalSummary);
      setCatalogList(catalogItems);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleListingSaved(savedItem) {
    setIsNewListingOpen(false);
    let message = savedItem.catalogItemId + ' listed.';
    if (!savedItem.published) {
      message = message + ' Publish it to show it to renters.';
    }
    showToast(message);
    loadPage(user.hospitalId);
  }

  function handleTermsSaved(savedItem) {
    setItemToEdit(null);
    showToast('Rental terms of ' + savedItem.catalogItemId + ' saved.');
    loadPage(user.hospitalId);
  }

  async function handleTogglePublish(catalogItem) {
    try {
      setBusyItemId(catalogItem.catalogItemId);
      if (catalogItem.published) {
        await catalogService.unpublishCatalogItem(catalogItem.catalogItemId);
        showToast(catalogItem.catalogItemId + ' unpublished; renters can no longer see it.');
      } else {
        await catalogService.publishCatalogItem(catalogItem.catalogItemId);
        showToast(catalogItem.catalogItemId + ' published to the rental marketplace.');
      }
      loadPage(user.hospitalId);
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setBusyItemId(null);
    }
  }

  function renderPublishButton(catalogItem) {
    const isBusy = busyItemId === catalogItem.catalogItemId;
    if (!catalogItem.published) {
      return (
        <button type="button" className="btn btn-primary btn-xs" disabled={isBusy} onClick={() => handleTogglePublish(catalogItem)}>
          Publish
        </button>
      );
    }
    // Unpublishing is only possible while nobody has booked the device (the server checks again).
    const canUnpublish = UNPUBLISHABLE_CATALOG_STATUSES.includes(catalogItem.catalogStatus);
    return (
      <button type="button" className="btn btn-secondary btn-xs" disabled={isBusy || !canUnpublish}
        title={canUnpublish ? '' : 'Cannot unpublish while the device is booked'} onClick={() => handleTogglePublish(catalogItem)}>
        Unpublish
      </button>
    );
  }

  const columns = [
    {
      key: 'catalogItemId',
      label: 'Catalog / Asset',
      render: (item) => (
        <span>
          <strong className="mono">{item.catalogItemId}</strong>
          <div className="small-text muted-text mono">{item.assetId}</div>
        </span>
      ),
    },
    {
      key: 'displayName',
      label: 'Equipment',
      render: (item) => (
        <span>
          <strong>{item.displayName}</strong>
          <div className="small-text muted-text">{item.manufacturer} {item.modelName} • {item.serialNumber}</div>
        </span>
      ),
    },
    { key: 'rentalCategory', label: 'Category', render: (item) => getRentalCategoryLabel(item.rentalCategory) },
    {
      key: 'terms',
      label: 'Terms',
      render: (item) => (
        <span>
          {formatCurrency(item.dailyRate)} / Day
          <div className="small-text muted-text">Deposit {formatCurrency(item.securityDeposit)} • Min {item.minRentalDays} days</div>
        </span>
      ),
    },
    {
      key: 'catalogStatus',
      label: 'Status',
      render: (item) => (
        <div className="hospital-rental-catalog-badges">
          <StatusBadge status={item.catalogStatus} />
          <StatusBadge status={getPublishState(item)} />
        </div>
      ),
    },
    {
      key: 'bookable',
      label: 'Bookable',
      render: (item) => (
        <span>
          <StatusBadge status={getBookableState(item)} />
          <NotBookableReasons catalogItem={item} />
        </span>
      ),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (item) => (
        <div className="table-actions hospital-rental-catalog-actions">
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => setReadinessItem(item)}>Readiness</button>
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => setItemToEdit(item)}>Edit Terms</button>
          {renderPublishButton(item)}
        </div>
      ),
    },
  ];

  if (isLoading) {
    return <Loader text="Loading rental catalog..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={() => loadPage(user.hospitalId)} />;
  }

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>Branch Rental Catalog:</strong> List your hospital&apos;s Rental Pool devices for external renters. A device is
          bookable only when it is published, available, cleared by maintenance, certified clean and in good condition.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Catalog Items" value={summary.catalogItems} accent="navy" />
        <StatCard label="Published" value={summary.publishedItems} accent="teal" />
        <StatCard label="Bookable Now" value={summary.bookableItems} accent="green" />
        <StatCard label="Reserved" value={summary.reservedItems} accent="blue" />
        <StatCard label="Pending Requests" value={summary.pendingRequests} accent="amber" />
        <StatCard label="Awaiting Dispatch" value={summary.awaitingDispatch} accent="slate" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">My Hospital Rental Catalog ({catalogList.length})</h2>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => setIsNewListingOpen(true)}>+ List an Asset</button>
        </div>
        <DataTable columns={columns} rows={catalogList} rowKey="catalogItemId"
          emptyText="No catalog items yet. Use “+ List an Asset” to offer a Rental Pool device to external renters." />
      </div>

      <Modal title="List an Asset for Rental" isOpen={isNewListingOpen} onClose={() => setIsNewListingOpen(false)}>
        <CatalogItemForm catalogItem={null} onSaved={handleListingSaved} onCancel={() => setIsNewListingOpen(false)} />
      </Modal>

      {itemToEdit && (
        <Modal title={'Edit Rental Terms — ' + itemToEdit.catalogItemId} isOpen onClose={() => setItemToEdit(null)}>
          <CatalogItemForm catalogItem={itemToEdit} onSaved={handleTermsSaved} onCancel={() => setItemToEdit(null)} />
        </Modal>
      )}

      <CatalogReadinessModal catalogItem={readinessItem} onClose={() => setReadinessItem(null)} />
    </>
  );
}

export default HospitalRentalCatalogPage;
