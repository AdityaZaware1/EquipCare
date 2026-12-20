-- =====================================================================
-- maintenance-service: V1_1 - DEMO DATA for development.
-- The prototype's maintenance / calibration / inspection / sanitization JSON files are empty,
-- so these are a few demo rows for the seeded inventory assets (they match the asset dates in
-- inventory-service's seed: last maintenance 2026-10-15, last calibration 2026-09-20).
-- =====================================================================

INSERT INTO maintenance_record (maintenance_id, asset_id, hospital_id, equipment_name, serial_number, maintenance_type,
                                outcome_status, cost, notes, technician_id, ticket_id, performed_at) VALUES
('MNT-000001', 'EQ-VNT-000001', 'HOSP-001', 'ICU Mechanical Ventilator', 'SN-MED-VNT-1001', 'PREVENTIVE', 'CLEARED', 0,
 'Quarterly preventive service, filters replaced.', 'EMP-007', NULL, TIMESTAMP '2026-10-15 10:00:00'),
('MNT-000002', 'EQ-VNT-000003', 'HOSP-001', 'ICU Mechanical Ventilator', 'SN-MED-VNT-1003', 'PREVENTIVE', 'CLEARED', 2500,
 'Preventive service, oxygen sensor replaced.', 'EMP-007', NULL, TIMESTAMP '2026-10-15 14:00:00'),
('MNT-000003', 'EQ-MON-000001', 'HOSP-001', 'Multiparameter Patient Monitor', 'SN-PHI-MON-1001', 'PREVENTIVE', 'CLEARED', 0,
 'Preventive service, battery health OK.', 'EMP-007', NULL, TIMESTAMP '2026-10-15 16:00:00');

INSERT INTO calibration_record (calibration_id, asset_id, hospital_id, equipment_name, serial_number, result_status,
                                certificate_no, next_due_date, notes, technician_id, performed_at) VALUES
('CAL-000001', 'EQ-VNT-000001', 'HOSP-001', 'ICU Mechanical Ventilator', 'SN-MED-VNT-1001', 'VALID', 'CERT-CAL-2026-0001',
 DATE '2027-03-19', 'Flow and pressure calibration within tolerance.', 'EMP-007', TIMESTAMP '2026-09-20 11:00:00'),
('CAL-000002', 'EQ-VNT-000008', NULL, 'ICU Mechanical Ventilator', 'SN-MED-VNT-1008', 'VALID', 'CERT-CAL-2026-0002',
 DATE '2027-03-19', 'Calibrated at the central hub.', 'EMP-007', TIMESTAMP '2026-09-20 15:00:00'),
('CAL-000003', 'EQ-VNT-000007', 'HOSP-003', 'ICU Mechanical Ventilator', 'SN-MED-VNT-1007', 'VALID', 'CERT-CAL-2026-0003',
 DATE '2026-11-01', 'Last calibration (now expired).', 'EMP-008', TIMESTAMP '2026-05-01 10:00:00');

INSERT INTO inspection_record (inspection_id, asset_id, hospital_id, equipment_name, serial_number, result,
                               checklist_score, notes, inspector_id, performed_at) VALUES
('INSP-000001', 'EQ-VNT-000001', 'HOSP-001', 'ICU Mechanical Ventilator', 'SN-MED-VNT-1001', 'PASSED', 100,
 'Electrical safety and alarm test passed.', 'EMP-007', TIMESTAMP '2026-10-15 10:30:00'),
('INSP-000002', 'EQ-VNT-000009', 'HOSP-001', 'Transport & ICU Ventilator', 'SN-DRÄ-VNT-1009', 'PASSED', 96,
 'Minor label wear, otherwise OK.', 'EMP-007', TIMESTAMP '2026-10-15 12:00:00');

INSERT INTO sanitization_record (sanitization_id, certificate_no, asset_id, hospital_id, equipment_name, serial_number,
                                 request_id, protocol, asset_condition, notes, performed_by, performed_at) VALUES
('SREC-000001', 'SAN-000001', 'EQ-VNT-000001', 'HOSP-001', 'ICU Mechanical Ventilator', 'SN-MED-VNT-1001', NULL,
 'UV-C + Medical Grade Bio-Disinfection (NABH SOP)', 'EXCELLENT', 'Routine sanitization.', 'EMP-013',
 TIMESTAMP '2026-12-03 09:00:00'),
('SREC-000002', 'SAN-000002', 'EQ-VNT-000007', 'HOSP-003', 'ICU Mechanical Ventilator', 'SN-MED-VNT-1007', NULL,
 'UV-C + Medical Grade Bio-Disinfection (NABH SOP)', 'EXCELLENT', 'Cleaned while waiting for biomed checks.',
 'EMP-013', TIMESTAMP '2026-12-10 10:00:00');

-- Next ids continue after the demo rows.
SELECT setval('maintenance_id_seq', 3);
SELECT setval('calibration_id_seq', 3);
SELECT setval('inspection_id_seq', 2);
SELECT setval('sanitization_record_id_seq', 2);
SELECT setval('sanitization_certificate_seq', 2);
