// Report numbers computed by the server (docs/phase-7-api-contract.md section 5).
// React only draws them (CSS bars) and turns the CSV rows into a file.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// Logistics Reports & Analytics: KPIs, monthly trend (last "months" months), stage distribution, drivers.
export async function getLogisticsReportSummary(months) {
  const response = await api.get(API_PATHS.LOGISTICS_REPORT_SUMMARY, { params: { months } });
  return response.data;
}

// Rows for the "Export Deliveries CSV" button.
export async function getLogisticsDeliveryRows() {
  const response = await api.get(API_PATHS.LOGISTICS_REPORT_DELIVERIES);
  return response.data;
}

// Branch report. A hospital manager always gets their own hospital (hospitalId may be left empty);
// Inventory Manager and Group Admin must pass a hospitalId.
export async function getHospitalReport(hospitalId) {
  const response = await api.get(API_PATHS.HOSPITAL_REPORT, { params: removeEmptyValues({ hospitalId }) });
  return response.data;
}

// Rows for the "Export Catalog CSV" button.
export async function getHospitalCatalogRows(hospitalId) {
  const response = await api.get(API_PATHS.HOSPITAL_REPORT_CATALOG_ROWS, { params: removeEmptyValues({ hospitalId }) });
  return response.data;
}
