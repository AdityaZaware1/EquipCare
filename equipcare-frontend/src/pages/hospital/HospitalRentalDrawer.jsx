import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Drawer from '../../components/common/Drawer';
import ErrorMessage from '../../components/common/ErrorMessage';
import KeyValue from '../../components/common/KeyValue';
import StatusBadge from '../../components/common/StatusBadge';
import RentalDeliveryLegs from '../../components/domain/RentalDeliveryLegs';
import { buildExtensionColumns } from '../../components/domain/extensionColumns';
import * as extensionService from '../../services/extensionService';
import { JOB_TYPES } from '../../constants/logistics';
import { formatCurrency, formatDate, formatText } from '../../utils/format';
import { formatRentalPeriod } from '../../utils/rentals';
import './HospitalRentalDrawer.css';

/**
 * Details of one rental of the manager's hospital (slides in from the right): contract facts, the active return,
 * the extension requests and both delivery legs (delivery to the renter, return pickup) with their trackers.
 * For a return pickup the hospital manager is the receiver, so "Resend OTP" is shown there.
 *
 * Props:
 *   rental  -> the RentalResponse to show (null = closed)
 *   onClose -> called when the drawer is closed
 */
function HospitalRentalDrawerContent({ rental, onClose }) {
  const [extensionList, setExtensionList] = useState([]);
  const [extensionsError, setExtensionsError] = useState('');

  useEffect(() => {
    if (!rental) {
      return;
    }
    loadExtensions(rental.rentalId);
  }, [rental]);

  async function loadExtensions(rentalId) {
    try {
      setExtensionsError('');
      const extensions = await extensionService.getExtensions(rentalId);
      setExtensionList(extensions);
    } catch (error) {
      setExtensionsError(error.message);
    }
  }

  if (!rental) {
    return null;
  }

  return (
    <Drawer isOpen kicker="RENTAL CONTRACT" title={rental.contractNo} onClose={onClose}>
      <div className="hospital-rental-drawer-content">
        <div className="card">
          <div className="card-body kv-grid">
            <KeyValue label="Rental ID"><span className="mono">{rental.rentalId}</span></KeyValue>
            <KeyValue label="Status"><StatusBadge status={rental.status} /></KeyValue>
            <KeyValue label="Equipment">{rental.displayName} <span className="mono small-text">({rental.assetId})</span></KeyValue>
            <KeyValue label="Renter">{formatText(rental.renterName)} <span className="mono small-text">({rental.renterId})</span></KeyValue>
            <KeyValue label="Facility">{formatText(rental.facilityName)}</KeyValue>
            <KeyValue label="Delivery Address">{formatText(rental.deliveryAddress)}</KeyValue>
            <KeyValue label="Rental Period">{formatRentalPeriod(rental.startDate, rental.endDate)}</KeyValue>
            <KeyValue label="Total Cost">{formatCurrency(rental.totalCost)}</KeyValue>
            {rental.activeReturn && (
              <KeyValue label={'Return ' + rental.activeReturn.returnId}>
                <StatusBadge status={rental.activeReturn.status} /> <span className="small-text">pickup {formatDate(rental.activeReturn.preferredDate)}</span>
              </KeyValue>
            )}
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Delivery Legs</h3>
          </div>
          <div className="card-body">
            <RentalDeliveryLegs rentalId={rental.rentalId} receiverJobType={JOB_TYPES.RETURN_PICKUP} />
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Extension Requests ({extensionList.length})</h3>
          </div>
          {extensionsError && (
            <div className="card-body">
              <ErrorMessage message={extensionsError} onRetry={() => loadExtensions(rental.rentalId)} />
            </div>
          )}
          {!extensionsError && (
            <DataTable columns={buildExtensionColumns()} rows={extensionList} rowKey="extensionId" emptyText="No extension requests." />
          )}
        </div>
      </div>
    </Drawer>
  );
}

// key = rental id: a fresh drawer for every rental, so old data is never shown by mistake.
function HospitalRentalDrawer({ rental, onClose }) {
  const drawerKey = rental ? rental.rentalId : 'closed';
  return <HospitalRentalDrawerContent key={drawerKey} rental={rental} onClose={onClose} />;
}

export default HospitalRentalDrawer;
