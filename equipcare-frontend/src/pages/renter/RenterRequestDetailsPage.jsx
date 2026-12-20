import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import StatusBadge from '../../components/common/StatusBadge';
import InfoField from '../../components/common/InfoField';
import TimelineStepper from '../../components/common/TimelineStepper';
import Modal from '../../components/common/Modal';
import ReasonForm from '../../components/common/ReasonForm';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import * as rentalRequestService from '../../services/rentalRequestService';
import * as rentalService from '../../services/rentalService';
import { useToast } from '../../hooks/useToast';
import { RENTER_PATHS, buildCatalogItemPath } from '../../constants/menus';
import { CANCELLABLE_RENTAL_REQUEST_STATUSES, STOPPED_RENTAL_REQUEST_STATUSES } from '../../constants/rental';
import { formatCurrency, formatDate, formatDateTime, formatText } from '../../utils/format';
import { textOrNull } from '../../utils/formValues';
import { buildRentalRequestTimeline } from '../../utils/rentals';
import './RenterRequestDetailsPage.css';

/**
 * Rental Request Details ("/renter/requests/:requestId"), ported from EquipCare_Updated/external-renter/request-details.html.
 * One request of the renter: equipment, period, cost, the timeline (Submitted → Decision → Awaiting Dispatch),
 * the hospital's decision notes and, after approval, the rental contract. Pending requests can be cancelled.
 */
function RenterRequestDetailsPage() {
  const { requestId } = useParams();
  const { showToast } = useToast();

  const [request, setRequest] = useState(null);
  const [rental, setRental] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [isCancelOpen, setIsCancelOpen] = useState(false);

  useEffect(() => {
    loadRequest(requestId);
  }, [requestId]);

  async function loadRequest(id) {
    try {
      setIsLoading(true);
      setLoadError('');
      const loadedRequest = await rentalRequestService.getRentalRequestById(id);
      setRequest(loadedRequest);
      loadRental(loadedRequest.rentalId);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // The rental (contract) exists only after approval. Not critical: the request is still shown if this fails.
  async function loadRental(rentalId) {
    if (!rentalId) {
      setRental(null);
      return;
    }
    try {
      const loadedRental = await rentalService.getRentalById(rentalId);
      setRental(loadedRental);
    } catch (error) {
      console.warn('Could not load the rental ' + rentalId + ':', error.message);
    }
  }

  function handleCancelled(cancelledRequest) {
    setIsCancelOpen(false);
    setRequest(cancelledRequest);
    showToast('Request ' + cancelledRequest.requestId + ' cancelled; the equipment is available again.');
  }

  if (isLoading) {
    return <Loader text="Loading request..." />;
  }

  if (loadError) {
    return (
      <div className="card card-body form-stack">
        <ErrorMessage message={loadError} onRetry={() => loadRequest(requestId)} />
        <div>
          <Link to={RENTER_PATHS.REQUESTS} className="btn btn-secondary btn-sm">← Back to Requests</Link>
        </div>
      </div>
    );
  }

  const isCancellable = CANCELLABLE_RENTAL_REQUEST_STATUSES.includes(request.status);
  const isStopped = STOPPED_RENTAL_REQUEST_STATUSES.includes(request.status);

  return (
    <>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Request {request.requestId}</h2>
            <p className="card-subtitle">Contract No. <span className="mono">{formatText(request.contractNo)}</span></p>
          </div>
          <StatusBadge status={request.status} />
        </div>
        <div className="card-body form-stack">
          <div className="renter-request-details-timeline">
            <TimelineStepper stepList={buildRentalRequestTimeline(request)} isStopped={isStopped} />
          </div>

          <div className="grid-2">
            <InfoField label="Equipment Name">
              <Link to={buildCatalogItemPath(request.catalogItemId)} className="btn-link renter-request-details-link">
                {request.displayName}
              </Link>
            </InfoField>
            <InfoField label="Catalog ID / Asset ID">
              <span className="mono">{request.catalogItemId} / {request.assetId}</span>
            </InfoField>
            <InfoField label="Owning Hospital (Approver)">{formatText(request.hospitalName)}</InfoField>
            <InfoField label="Your Facility">{formatText(request.facilityName)}</InfoField>
          </div>

          <div className="grid-3">
            <InfoField label="Requested On">{formatDateTime(request.createdAt)}</InfoField>
            <InfoField label="Rental Start Date">{formatDate(request.startDate)}</InfoField>
            <InfoField label="Rental End Date">{formatDate(request.endDate)}</InfoField>
            <InfoField label="Rental Duration">{request.durationDays} Days</InfoField>
            <InfoField label={'Rental Cost (' + formatCurrency(request.dailyRate) + ' / Day)'}>{formatCurrency(request.rentalCost)}</InfoField>
            <InfoField label="Security Deposit">{formatCurrency(request.securityDeposit)}</InfoField>
          </div>

          <InfoField label="Delivery Address">{formatText(request.deliveryAddress)}</InfoField>

          <InfoField label="Purpose / Notes">
            <span className="renter-request-details-plain">{formatText(request.notes)}</span>
          </InfoField>

          {request.decidedAt && (
            <InfoField label={'Hospital Decision (' + formatDateTime(request.decidedAt) + ')'}>
              <span className="renter-request-details-plain">{formatText(request.decisionNotes)}</span>
            </InfoField>
          )}

          {request.rentalId && (
            <div className="callout callout-teal">
              <span>
                <strong>Rental approved — contract {request.contractNo}.</strong> Rental <span className="mono">{request.rentalId}</span>
                {rental && <> is <StatusBadge status={rental.status} /></>}. The Logistics Team will schedule the delivery.
              </span>
            </div>
          )}

          <div className="renter-request-details-footer">
            <Link to={RENTER_PATHS.REQUESTS} className="btn btn-secondary">← Back to Requests</Link>
            {isCancellable && (
              <button type="button" className="btn btn-danger" onClick={() => setIsCancelOpen(true)}>
                Cancel Pending Request
              </button>
            )}
          </div>
        </div>
      </div>

      {isCancelOpen && (
        <Modal title={'Cancel Rental Request — ' + request.requestId} isOpen onClose={() => setIsCancelOpen(false)}>
          <ReasonForm
            introText={'Cancel your request for ' + request.displayName + '? The device is released for other renters.'}
            reasonLabel="Cancellation Reason"
            placeholder="e.g., No longer needed"
            confirmLabel="Cancel Request"
            isReasonRequired={false}
            onConfirm={(reason) => rentalRequestService.cancelRentalRequest(request.requestId, textOrNull(reason))}
            onSaved={handleCancelled}
            onCancel={() => setIsCancelOpen(false)}
          />
        </Modal>
      )}
    </>
  );
}

export default RenterRequestDetailsPage;
