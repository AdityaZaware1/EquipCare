import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Tabs from '../../components/common/Tabs';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import DeliveryTrackingDrawer from './DeliveryTrackingDrawer';
import * as deliveryService from '../../services/deliveryService';
import {
  DELIVERY_LIST_FILTERS,
  DELIVERY_QUERY_PARAM,
  JOB_TYPES,
  OTP_ENTRY_STAGE,
  getOtpDisplayState,
} from '../../constants/logistics';
import { formatDateTime, formatText } from '../../utils/format';

const TAB_LIST = [
  { key: DELIVERY_LIST_FILTERS.ACTIVE, label: 'Active & Dispatched' },
  { key: DELIVERY_LIST_FILTERS.COMPLETED, label: 'Completed (OTP Verified)' },
];

const FILTER_FIELDS = [{ name: 'search', label: 'Search', type: 'search', placeholder: 'Delivery ID, equipment, driver or destination...' }];

function deliveryMatchesSearch(delivery, searchText) {
  const cleanSearch = searchText.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [delivery.deliveryId, delivery.jobId, delivery.equipmentName, delivery.driverName, delivery.vehicleNumber, delivery.dropAddress]
    .join(' ')
    .toLowerCase();
  return searchableText.includes(cleanSearch);
}

function countDeliveries(deliveryList, fieldName, value) {
  return deliveryList.filter((delivery) => delivery[fieldName] === value).length;
}

/**
 * Active Dispatches & OTP ("/logistics/deliveries"), ported from EquipCare_Updated/logistics-team/active-deliveries.html
 * + track-otp.html. Lists the rental deliveries and return pickups on the road; "Track & OTP" opens the tracking drawer
 * (advance stage, notes, verify the OTP the receiver gives the driver). ?delivery=DLV-... opens that drawer directly.
 */
function LogisticsDeliveriesPage() {
  const [searchParams, setSearchParams] = useSearchParams();

  const [activeTab, setActiveTab] = useState(DELIVERY_LIST_FILTERS.ACTIVE);
  const [deliveryList, setDeliveryList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({ search: '' });

  const selectedDeliveryId = searchParams.get(DELIVERY_QUERY_PARAM);

  useEffect(() => {
    loadDeliveries(activeTab);
  }, [activeTab]);

  async function loadDeliveries(listFilter) {
    try {
      setIsLoading(true);
      setLoadError('');
      const deliveries = await deliveryService.getDeliveries({ status: listFilter });
      setDeliveryList(deliveries);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // The open drawer is kept in the URL, so a link from Rental Deliveries & Pickups can open it.
  function openDrawer(deliveryId) {
    setSearchParams({ [DELIVERY_QUERY_PARAM]: deliveryId });
  }

  function closeDrawer() {
    setSearchParams({});
  }

  const columns = [
    { key: 'deliveryId', label: 'Delivery ID', render: (delivery) => <strong className="mono">{delivery.deliveryId}</strong> },
    { key: 'jobType', label: 'Type', render: (delivery) => <StatusBadge status={delivery.jobType} /> },
    { key: 'equipmentName', label: 'Equipment', render: (delivery) => <strong>{formatText(delivery.equipmentName)}</strong> },
    { key: 'dropAddress', label: 'Destination', render: (delivery) => <span className="small-text">{formatText(delivery.dropAddress)}</span> },
    {
      key: 'driver',
      label: 'Driver / Vehicle',
      render: (delivery) => (
        <span>
          {formatText(delivery.driverName)}
          <div className="mono small-text muted-text">{formatText(delivery.vehicleNumber)}</div>
        </span>
      ),
    },
    { key: 'stage', label: 'Stage', render: (delivery) => <StatusBadge status={delivery.stage} /> },
    { key: 'expectedArrivalAt', label: 'ETA', render: (delivery) => formatDateTime(delivery.expectedArrivalAt) },
    { key: 'otp', label: 'OTP', render: (delivery) => <StatusBadge status={getOtpDisplayState(delivery)} /> },
    {
      key: 'actions',
      label: 'Action',
      render: (delivery) => (
        <button type="button" className="btn btn-primary btn-xs" onClick={() => openDrawer(delivery.deliveryId)}>Track &amp; OTP</button>
      ),
    },
  ];

  const filteredDeliveries = deliveryList.filter((delivery) => deliveryMatchesSearch(delivery, filterValues.search));

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>OTP Handover Rule:</strong> A delivery becomes <strong>Delivered</strong> only when the driver enters the
          6-digit OTP held by the receiver (the renter for deliveries, the hospital manager for return pickups).
          Ask the receiver for the OTP.
        </span>
      </div>

      {activeTab === DELIVERY_LIST_FILTERS.ACTIVE && (
        <div className="kpi-grid">
          <StatCard label="Active Dispatches" value={deliveryList.length} foot="On the road" accent="teal" />
          <StatCard label="Awaiting OTP" value={countDeliveries(deliveryList, 'stage', OTP_ENTRY_STAGE)}
            foot="Reached destination" accent="amber" />
          <StatCard label="Rental Deliveries" value={countDeliveries(deliveryList, 'jobType', JOB_TYPES.RENTAL_DELIVERY)}
            foot="To the renter" accent="blue" />
          <StatCard label="Return Pickups" value={countDeliveries(deliveryList, 'jobType', JOB_TYPES.RETURN_PICKUP)}
            foot="Back to the hospital" accent="navy" />
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Active &amp; Dispatched Deliveries ({filteredDeliveries.length})</h2>
            <p className="card-subtitle">Monitor transit progress and complete OTP handover verification</p>
          </div>
        </div>
        <Tabs tabList={TAB_LIST} activeKey={activeTab} onChange={setActiveTab} />
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={(fieldName, newValue) => setFilterValues({ [fieldName]: newValue })} />

        {isLoading && <Loader text="Loading deliveries..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={() => loadDeliveries(activeTab)} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={filteredDeliveries} rowKey="deliveryId" emptyText="No deliveries found." />
        )}
      </div>

      <DeliveryTrackingDrawer deliveryId={selectedDeliveryId} onClose={closeDrawer} onChanged={() => loadDeliveries(activeTab)} />
    </>
  );
}

export default LogisticsDeliveriesPage;
