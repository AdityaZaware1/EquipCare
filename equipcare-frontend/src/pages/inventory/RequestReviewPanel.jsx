import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import KeyValue from '../../components/common/KeyValue';
import Loader from '../../components/common/Loader';
import StatusBadge from '../../components/common/StatusBadge';
import EligibleAssetPicker from './EligibleAssetPicker';
import * as requestService from '../../services/requestService';
import { CENTRAL_HOSPITAL_FILTER } from '../../constants/inventory';
import { DECIDABLE_REQUEST_STATUSES, REQUEST_DECISIONS } from '../../constants/sharing';
import { getStatusLabel } from '../../constants/statuses';
import { formatDate, formatText, getTodayIsoDate } from '../../utils/format';
import { textOrNull } from '../../utils/formValues';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import { formatRouteCodes } from '../../utils/transfers';

// The request can still be decided when its status allows it and units are still missing.
function canDecide(request) {
  return DECIDABLE_REQUEST_STATUSES.includes(request.status) && request.remainingQuantity > 0;
}

// Transfer IDs of the allocations that contain at least one of the chosen assets.
function findNewTransferIds(updatedRequest, chosenAssetIds) {
  const transferIds = [];
  for (const allocation of updatedRequest.allocations) {
    const containsChosenAsset = allocation.assetIds.some((assetId) => chosenAssetIds.includes(assetId));
    if (containsChosenAsset && allocation.transferId) {
      transferIds.push(allocation.transferId);
    }
  }
  return transferIds;
}

/**
 * Content of the "Review & Match" window on All Requests (inventory manager).
 * Ported from the prototype's openReviewDrawer (EquipCare_Updated/inventory-manager/requests.js).
 *
 * Loads the request (GET /requests/{id}) and, if it can still be decided, the eligible stock
 * (GET /requests/{id}/eligible-stock). The manager ticks asset IDs and chooses:
 *   Approve (ALLOCATE) / Mark Awaiting Availability / Reject  -> POST /requests/{id}/decision
 *
 * Props:
 *   requestId    -> the request to review
 *   hospitalList -> hospitals, to show names instead of IDs
 *   onDecided    -> called with (successText) after the server saved a decision
 */
function RequestReviewPanel({ requestId, hospitalList, onDecided }) {
  const [request, setRequest] = useState(null);
  const [stock, setStock] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [selectedAssetIds, setSelectedAssetIds] = useState([]);
  const [expectedDeliveryDate, setExpectedDeliveryDate] = useState('');
  const [decisionNotes, setDecisionNotes] = useState('');
  const [notesError, setNotesError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    loadReview(requestId);
  }, [requestId]);

  async function loadReview(requestIdToLoad) {
    try {
      setIsLoading(true);
      setLoadError('');
      const loadedRequest = await requestService.getRequestById(requestIdToLoad);
      setRequest(loadedRequest);
      setExpectedDeliveryDate(loadedRequest.requiredBy || '');
      if (canDecide(loadedRequest)) {
        const eligibleStock = await requestService.getEligibleStock(requestIdToLoad);
        setStock(eligibleStock);
      }
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // Sends one decision to the server. Returns the updated request, or null when it failed.
  async function sendDecision(decision) {
    setErrorMessage('');
    try {
      setIsSaving(true);
      const updatedRequest = await requestService.decideRequest(requestId, decision);
      return updatedRequest;
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
      return null;
    }
  }

  async function handleAllocate() {
    if (selectedAssetIds.length === 0) {
      setErrorMessage('Select at least one Asset ID.');
      return;
    }
    const updatedRequest = await sendDecision({
      decision: REQUEST_DECISIONS.ALLOCATE,
      assetIds: selectedAssetIds,
      expectedDeliveryDate: textOrNull(expectedDeliveryDate),
      notes: textOrNull(decisionNotes),
    });
    if (updatedRequest) {
      const transferIds = findNewTransferIds(updatedRequest, selectedAssetIds);
      onDecided('Allocated ' + selectedAssetIds.length + ' unit(s); created transfer(s) ' + transferIds.join(', ') + '.');
    }
  }

  async function handleAwaitAvailability() {
    const updatedRequest = await sendDecision({
      decision: REQUEST_DECISIONS.AWAIT_AVAILABILITY,
      assetIds: [],
      expectedDeliveryDate: null,
      notes: textOrNull(decisionNotes),
    });
    if (updatedRequest) {
      onDecided(updatedRequest.requestId + ' marked Awaiting Availability.');
    }
  }

  async function handleReject() {
    // A rejection must explain why, so the hospital manager understands the decision.
    if (decisionNotes.trim() === '') {
      setNotesError('Enter decision notes explaining the rejection.');
      return;
    }
    setNotesError('');
    const updatedRequest = await sendDecision({
      decision: REQUEST_DECISIONS.REJECT,
      assetIds: [],
      expectedDeliveryDate: null,
      notes: decisionNotes.trim(),
    });
    if (updatedRequest) {
      onDecided(updatedRequest.requestId + ' rejected.');
    }
  }

  function renderRequestDetails() {
    return (
      <div className="card">
        <div className="card-body">
          <div className="kv-grid">
            <KeyValue label="Requesting Hospital">{getLocationName(hospitalList, request.hospitalId)}</KeyValue>
            <KeyValue label="Requested By">{formatText(request.requestedBy)}</KeyValue>
            <KeyValue label="Equipment & Category">{request.equipmentName + ' (' + request.categoryName + ')'}</KeyValue>
            <KeyValue label="Quantity Needed">
              {request.remainingQuantity} remaining ({request.fulfilledQuantity}/{request.quantity} fulfilled)
            </KeyValue>
            <KeyValue label="Priority & Required By">
              <StatusBadge status={request.priority} /> • {formatDate(request.requiredBy)}
            </KeyValue>
            <KeyValue label="Status"><StatusBadge status={request.status} /></KeyValue>
          </div>
          <div className="small-text request-review-text"><strong>Purpose:</strong> {formatText(request.purpose)}</div>
          {request.specialSpecifications && (
            <div className="small-text muted-text"><strong>Specs:</strong> {request.specialSpecifications}</div>
          )}
          {request.notes && <div className="small-text muted-text"><strong>Notes:</strong> {request.notes}</div>}
          {request.decisionNotes && (
            <div className="small-text muted-text"><strong>Decision Notes:</strong> {request.decisionNotes}</div>
          )}
        </div>
      </div>
    );
  }

  function renderStockSummary() {
    const sourceColumns = [
      {
        key: 'source',
        label: 'Source',
        render: (source) => (
          <span>
            <strong>{getLocationName(hospitalList, source.sourceHospitalId)}</strong> ({getLocationCode(hospitalList, source.sourceHospitalId)})
          </span>
        ),
      },
      {
        key: 'eligible',
        label: 'Eligible Qty',
        render: (source) => (
          <span>
            <strong>{source.assets.length}</strong>{' '}
            {source.safeMaxPick < source.assets.length && (
              <span className="small-text muted-text">(max {source.safeMaxPick} safe)</span>
            )}
          </span>
        ),
      },
      { key: 'distanceKm', label: 'Distance', render: (source) => source.distanceKm + ' km' },
      { key: 'reserveNote', label: 'Reserve Protection', render: (source) => <span className="small-text">{formatText(source.reserveNote)}</span> },
    ];
    // The table needs a unique key per row; the central warehouse row has sourceHospitalId = null.
    const sourceRows = stock.sources.map((source) => ({ ...source, rowKey: source.sourceHospitalId || CENTRAL_HOSPITAL_FILTER }));
    const enoughStock = stock.totalEligible >= stock.remainingQuantity;

    return (
      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Automatic Eligible Stock Search</h3>
          <span className={enoughStock ? 'pill pill-green' : 'pill pill-amber'}>{stock.totalEligible} Eligible Found</span>
        </div>
        <div className="card-body small-text muted-text">
          Only maintained (Cleared, Valid Calibration, Passed Inspection) and Certified Clean units are shown.
          Excludes Fixed Reserves and Rental Pool units.
        </div>
        <DataTable columns={sourceColumns} rows={sourceRows} rowKey="rowKey" emptyText="No eligible stock found for this model." />
      </div>
    );
  }

  function renderDecisionForm() {
    const hasStock = stock.totalEligible > 0;
    return (
      <div className="card">
        <div className="card-body form-stack">
          <div className="request-review-pick-title">
            <span>Select Actual Physical Asset IDs (Up to {stock.remainingQuantity})</span>
            <span className="pill pill-blue">{selectedAssetIds.length} selected</span>
          </div>

          {!hasStock && (
            <div className="callout callout-warn">
              <span>No eligible stock available. Mark Awaiting Availability below.</span>
            </div>
          )}
          {hasStock && (
            <EligibleAssetPicker stock={stock} hospitalList={hospitalList} selectedAssetIds={selectedAssetIds}
              onChange={setSelectedAssetIds} />
          )}

          <div className="grid-form-2">
            <FormField label="Expected Delivery Date" htmlFor="review-expected-date">
              <input id="review-expected-date" type="date" min={getTodayIsoDate()} value={expectedDeliveryDate}
                onChange={(event) => setExpectedDeliveryDate(event.target.value)} />
            </FormField>
            <FormField label="Decision Notes" htmlFor="review-notes" error={notesError}>
              <input id="review-notes" type="text" value={decisionNotes} placeholder="Dispatch instructions / reason"
                onChange={(event) => setDecisionNotes(event.target.value)} />
            </FormField>
          </div>

          <ErrorMessage message={errorMessage} />

          <div className="request-review-actions">
            {hasStock && (
              <button type="button" className="btn btn-primary btn-sm" disabled={isSaving} onClick={handleAllocate}>
                Approve &amp; Auto-Create Transfer
              </button>
            )}
            <button type="button" className="btn btn-secondary btn-sm" disabled={isSaving} onClick={handleAwaitAvailability}>
              Mark Awaiting Availability
            </button>
            <button type="button" className="btn btn-danger btn-sm" disabled={isSaving} onClick={handleReject}>
              Reject Request
            </button>
          </div>
        </div>
      </div>
    );
  }

  function renderExistingAllocations() {
    if (request.allocations.length === 0) {
      return null;
    }
    const allocationColumns = [
      { key: 'allocationId', label: 'Allocation', render: (allocation) => <strong className="mono">{allocation.allocationId}</strong> },
      {
        key: 'route',
        label: 'Route',
        render: (allocation) => formatRouteCodes(hospitalList, allocation.sourceHospitalId, allocation.destinationHospitalId),
      },
      { key: 'assetIds', label: 'Asset IDs', render: (allocation) => <span className="mono small-text">{allocation.assetIds.join(', ')}</span> },
      { key: 'status', label: 'Status', render: (allocation) => <StatusBadge status={allocation.status} /> },
      { key: 'transferId', label: 'Transfer', render: (allocation) => <span className="mono">{formatText(allocation.transferId)}</span> },
    ];
    return (
      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Allocations for this Request ({request.allocations.length})</h3>
        </div>
        <DataTable columns={allocationColumns} rows={request.allocations} rowKey="allocationId" />
      </div>
    );
  }

  if (isLoading) {
    return <Loader text="Loading request and searching eligible stock..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={() => loadReview(requestId)} />;
  }

  const isDecidable = canDecide(request) && stock !== null;

  return (
    <div className="request-review">
      {renderRequestDetails()}
      {isDecidable && renderStockSummary()}
      {isDecidable && renderDecisionForm()}
      {!isDecidable && (
        <div className="callout callout-info">
          <span>This request is <strong>{getStatusLabel(request.status)}</strong> and needs no further decision.</span>
        </div>
      )}
      {renderExistingAllocations()}
    </div>
  );
}

export default RequestReviewPanel;
