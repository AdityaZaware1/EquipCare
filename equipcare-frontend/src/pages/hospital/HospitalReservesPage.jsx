import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import { buildHospitalReserveColumns } from './hospitalReserveColumns';
import * as reserveService from '../../services/reserveService';
import { useAuth } from '../../hooks/useAuth';
import { useHospitals } from '../../hooks/useHospitals';
import { getLocationCode } from '../../utils/lookups';

/**
 * Emergency Reserves ("/hospital/reserves"), ported from EquipCare_Updated/hospital-manager/reserves.*
 * Read-only list of this branch's reserve rules, with the live check from the server.
 */
function HospitalReservesPage() {
  const { user } = useAuth();
  const { hospitalList } = useHospitals();

  const [reserveList, setReserveList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    loadReserves(user.hospitalId);
  }, [user.hospitalId]);

  async function loadReserves(hospitalId) {
    try {
      setIsLoading(true);
      setLoadError('');
      const reserves = await reserveService.getReserves(hospitalId);
      setReserveList(reserves);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  return (
    <div className="card">
      <div className="card-header">
        <h2 className="card-title">Branch Emergency Reserve Floors ({getLocationCode(hospitalList, user.hospitalId)})</h2>
      </div>
      {isLoading && <Loader text="Loading reserve rules..." />}
      {loadError && (
        <div className="card-body">
          <ErrorMessage message={loadError} onRetry={() => loadReserves(user.hospitalId)} />
        </div>
      )}
      {!isLoading && !loadError && (
        <DataTable columns={buildHospitalReserveColumns()} rows={reserveList} rowKey="reserveId"
          emptyText="No reserve rules configured for this branch." />
      )}
    </div>
  );
}

export default HospitalReservesPage;
