import { useEffect, useState } from 'react';
import * as hospitalService from '../services/hospitalService';

/**
 * Loads the hospital list once when the component appears.
 * The inventory API only sends hospital IDs, so pages use this list to show names and codes
 * (with getLocationName / getLocationCode from utils/lookups.js).
 *
 * Usage:
 *   const { hospitalList, hospitalsError } = useHospitals();
 *   getLocationName(hospitalList, asset.currentHospitalId)  -> "Metro City General Hospital" or "Central Warehouse"
 *
 * If the list cannot be loaded, the pages still work: they simply show the IDs instead of names.
 */
export function useHospitals() {
  const [hospitalList, setHospitalList] = useState([]);
  const [hospitalsError, setHospitalsError] = useState('');

  useEffect(() => {
    async function loadHospitals() {
      try {
        const hospitals = await hospitalService.getHospitals();
        setHospitalList(hospitals);
      } catch (error) {
        console.warn('Could not load the hospital list:', error.message);
        setHospitalsError(error.message);
      }
    }

    loadHospitals();
  }, []);

  return { hospitalList, hospitalsError };
}
