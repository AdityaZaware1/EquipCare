import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import ConfirmForm from '../../components/common/ConfirmForm';
import DataTable from '../../components/common/DataTable';
import InfoField from '../../components/common/InfoField';
import Modal from '../../components/common/Modal';
import StatusBadge from '../../components/common/StatusBadge';
import TimelineStepper from '../../components/common/TimelineStepper';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import RentalDeliveryLegs from '../../components/domain/RentalDeliveryLegs';
import { buildExtensionColumns } from '../../components/domain/extensionColumns';
import RentalActionButtons from './RentalActionButtons';
import RentalActionModal from './RentalActionModal';
import RentalSupportTickets from './RentalSupportTickets';
import ReportDeliveryProblemModal from './ReportDeliveryProblemModal';
import { getRentalActionMessage } from './renterRentalActions';
import * as extensionService from '../../services/extensionService';
import * as rentalService from '../../services/rentalService';
import { useToast } from '../../hooks/useToast';
import { RENTER_PATHS, buildRentalRequestPath } from '../../constants/menus';
import { JOB_TYPES } from '../../constants/logistics';
import { CANCELLABLE_EXTENSION_STATUSES } from '../../constants/rental';
import { formatCurrency, formatDate, formatDateTime, formatText } from '../../utils/format';
import { buildRentalTimeline } from '../../utils/rentals';
import './RenterRentalDetailsPage.css';

/**
 * Rental Details ("/renter/rentals/:rentalId"): one rental of the renter with the timeline
 * (Approved → Dispatched → Active → Return Requested → Returned), delivery tracking (stage, driver, ETA and
 * "Resend OTP" while the renter is the receiver), the extension requests, and the actions that the prototype had on
 * separate pages (rental-extension, return-request, raise-maintenance, raise-sanitization) as pop-up windows.
 * Phase 7: "Report a delivery problem" raises a logistics support ticket, listed in the "Support Tickets" card.
 */
function RenterRentalDetailsPage() {
  const { rentalId } = useParams();
  const { showToast } = useToast();

  const [rental, setRental] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [extensionList, setExtensionList] = useState([]);
  const [extensionsError, setExtensionsError] = useState('');

  const [openAction, setOpenAction] = useState(null);
  const [extensionToCancel, setExtensionToCancel] = useState(null);
  const [isReportingProblem, setIsReportingProblem] = useState(false);
  const [ticketsReloadKey, setTicketsReloadKey] = useState(0);

  useEffect(() => {
    loadRental(rentalId);
  }, [rentalId]);

  async function loadRental(idToLoad) {
    try {
      setIsLoading(true);
      setLoadError('');
      const loadedRental = await rentalService.getRentalById(idToLoad);
      setRental(loadedRental);
      loadExtensions(idToLoad);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // The extension list is a separate call; if it fails, the rental is still shown.
  async function loadExtensions(idToLoad) {
    try {
      setExtensionsError('');
      const extensions = await extensionService.getExtensions(idToLoad);
      setExtensionList(extensions);
    } catch (error) {
      setExtensionsError(error.message);
    }
  }

  function handleActionSaved(result, actionName, actionRental) {
    setOpenAction(null);
    showToast(getRentalActionMessage(actionName, result, actionRental));
    loadRental(rentalId);
  }

  function handleExtensionCancelled(cancelledExtension) {
    setExtensionToCancel(null);
    showToast('Extension ' + cancelledExtension.extensionId + ' cancelled.');
    loadRental(rentalId);
  }

  function handleProblemReported(createdTicket) {
    setIsReportingProblem(false);
    showToast('Support ticket ' + createdTicket.ticketId + ' sent to the logistics team.');
    setTicketsReloadKey(ticketsReloadKey + 1);
  }

  function renderExtensionAction(extension) {
    if (!CANCELLABLE_EXTENSION_STATUSES.includes(extension.status)) {
      return <span className="muted-text">—</span>;
    }
    return (
      <button type="button" className="btn btn-danger btn-xs" onClick={() => setExtensionToCancel(extension)}>Cancel</button>
    );
  }

  function renderActiveReturn() {
    const activeReturn = rental.activeReturn;
    if (!activeReturn) {
      return null;
    }
    return (
      <div className="callout callout-warn">
        <span>
          <strong>Return {activeReturn.returnId}</strong> (<StatusBadge status={activeReturn.returnType} />) — preferred pickup
          {' '}{formatDate(activeReturn.preferredDate)} from {formatText(activeReturn.pickupAddress)}.
        </span>
        <StatusBadge status={activeReturn.status} />
      </div>
    );
  }

  if (isLoading && !rental) {
    return <Loader text="Loading rental..." />;
  }

  if (loadError) {
    return (
      <div className="card card-body form-stack">
        <ErrorMessage message={loadError} onRetry={() => loadRental(rentalId)} />
        <div>
          <Link to={RENTER_PATHS.RENTALS} className="btn btn-secondary btn-sm">← Back to Rental History</Link>
        </div>
      </div>
    );
  }

  return (
    <>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Rental {rental.contractNo}</h2>
            <p className="card-subtitle">Rental ID <span className="mono">{rental.rentalId}</span></p>
          </div>
          <StatusBadge status={rental.status} />
        </div>
        <div className="card-body form-stack">
          <TimelineStepper stepList={buildRentalTimeline(rental)} />

          {renderActiveReturn()}

          <div className="grid-3">
            <InfoField label="Equipment">{rental.displayName}</InfoField>
            <InfoField label="Catalog ID / Asset ID"><span className="mono">{rental.catalogItemId} / {rental.assetId}</span></InfoField>
            <InfoField label="Owning Hospital">{formatText(rental.hospitalName)}</InfoField>
            <InfoField label="Rental Start Date">{formatDate(rental.startDate)}</InfoField>
            <InfoField label="Rental End Date">{formatDate(rental.endDate)}</InfoField>
            <InfoField label="Total Cost">{formatCurrency(rental.totalCost)}</InfoField>
            <InfoField label="Your Facility">{formatText(rental.facilityName)}</InfoField>
            <InfoField label="Delivery Address">{formatText(rental.deliveryAddress)}</InfoField>
            <InfoField label="Rental Request">
              <Link to={buildRentalRequestPath(rental.requestId)} className="btn-link renter-rental-details-link">{rental.requestId}</Link>
            </InfoField>
          </div>

          <div className="renter-rental-details-footer">
            <Link to={RENTER_PATHS.RENTALS} className="btn btn-secondary">← Back to Rental History</Link>
            <div className="renter-rental-details-actions">
              <RentalActionButtons rental={rental} sizeClass="btn-sm" onAction={(actionName) => setOpenAction({ actionName, rental })} />
            </div>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Delivery Tracking</h2>
            <p className="card-subtitle">Stage, driver and expected arrival of the delivery and the return pickup</p>
          </div>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setIsReportingProblem(true)}>
            Report a delivery problem
          </button>
        </div>
        <div className="card-body">
          <RentalDeliveryLegs rentalId={rental.rentalId} receiverJobType={JOB_TYPES.RENTAL_DELIVERY} />
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Extension Requests ({extensionList.length})</h2>
            <p className="card-subtitle">Each extension is approved or rejected by {formatText(rental.hospitalName)}</p>
          </div>
        </div>
        {extensionsError && (
          <div className="card-body">
            <ErrorMessage message={extensionsError} onRetry={() => loadExtensions(rentalId)} />
          </div>
        )}
        {!extensionsError && (
          <DataTable columns={buildExtensionColumns(renderExtensionAction)} rows={extensionList} rowKey="extensionId"
            emptyText="No extension requests for this rental." />
        )}
      </div>

      <RentalSupportTickets rentalId={rental.rentalId} reloadKey={ticketsReloadKey} />

      <RentalActionModal openAction={openAction} onClose={() => setOpenAction(null)} onSaved={handleActionSaved} />

      {isReportingProblem && (
        <ReportDeliveryProblemModal rental={rental} onSaved={handleProblemReported} onClose={() => setIsReportingProblem(false)} />
      )}

      {extensionToCancel && (
        <Modal title={'Cancel Extension — ' + extensionToCancel.extensionId} isOpen onClose={() => setExtensionToCancel(null)}>
          <ConfirmForm
            introText={'Withdraw your request to extend the rental until ' + formatDate(extensionToCancel.requestedEndDate) +
              '? Requested on ' + formatDateTime(extensionToCancel.createdAt) + '.'}
            confirmLabel="Cancel Extension"
            onConfirm={() => extensionService.cancelExtension(extensionToCancel.extensionId)}
            onSaved={handleExtensionCancelled}
            onCancel={() => setExtensionToCancel(null)}
          />
        </Modal>
      )}
    </>
  );
}

export default RenterRentalDetailsPage;
