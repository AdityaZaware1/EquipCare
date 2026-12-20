-- =====================================================================
-- logistics-service: DEMO DATA for development.
--
-- Drivers: the 4 drivers of EquipCare_Updated/data/delivery-personnel.json (ids DP001 -> DP-001).
--
-- Demo story (matches rental-service V2_1 and inventory-service V5_1):
--   rental RNT-000101 (Patient Monitor EQ-MON-000107 of HOSP-002, renter EXT-DEMO-01) was delivered
--   on 2026-12-15 by Rahul Sharma: job LJ-000001 COMPLETED, delivery DLV-000001 DELIVERED.
--   The OTP of a finished delivery is not needed any more, so otp_hash is NULL.
-- =====================================================================

INSERT INTO delivery_personnel (personnel_id, full_name, phone, vehicle_number, vehicle_type, status, current_job_id, created_at, updated_at) VALUES
('DP-001', 'Rahul Sharma', '+91 9822011001', 'MH12AB1234', 'Heavy Medical Van',          'AVAILABLE', NULL, TIMESTAMP '2026-12-01 09:00:00', TIMESTAMP '2026-12-15 16:30:00'),
('DP-002', 'Priya Singh',  '+91 9822011002', 'MH12EF3456', 'Temperature-Controlled Van', 'AVAILABLE', NULL, TIMESTAMP '2026-12-01 09:00:00', TIMESTAMP '2026-12-01 09:00:00'),
('DP-003', 'Suresh Patil', '+91 9822011003', 'MH14XY9012', 'ICU Equipment Carrier',      'AVAILABLE', NULL, TIMESTAMP '2026-12-01 09:00:00', TIMESTAMP '2026-12-01 09:00:00'),
('DP-004', 'Amit Verma',   '+91 9822011004', 'MH12CD5678', 'Light Cargo Van',            'AVAILABLE', NULL, TIMESTAMP '2026-12-01 09:00:00', TIMESTAMP '2026-12-01 09:00:00');

INSERT INTO logistics_job (job_id, job_type, priority, status, rental_id, rental_request_id, return_id, catalog_item_id, asset_id, equipment_name, hospital_id, renter_id, receiver_user_id, pickup_address, drop_address, expected_date, notes, created_at, updated_at) VALUES
('LJ-000001', 'RENTAL_DELIVERY', 'HIGH', 'COMPLETED', 'RNT-000101', 'RR-000101', NULL, 'RC-000007', 'EQ-MON-000107', 'Patient Monitor', 'HOSP-002', 'EXT-DEMO-01', 'EXT-DEMO-01',
 'St. Jude Surgical & Trauma Center', 'Flat 301, Green Heights, Pune, Maharashtra - 411014', DATE '2026-12-15', 'Rental delivery for RNT-000101',
 TIMESTAMP '2026-12-14 10:00:00', TIMESTAMP '2026-12-15 16:30:00');

INSERT INTO delivery (delivery_id, job_id, personnel_id, vehicle_number, stage, expected_arrival_at, otp_hash, otp_sent_at, otp_failed_attempts, otp_verified_at, notes, dispatched_at, delivered_at, created_at, updated_at) VALUES
('DLV-000001', 'LJ-000001', 'DP-001', 'MH12AB1234', 'DELIVERED', TIMESTAMP '2026-12-15 16:00:00', NULL, TIMESTAMP '2026-12-15 09:00:00', 0, TIMESTAMP '2026-12-15 16:30:00',
 'Delivered to the renter. OTP verified.', TIMESTAMP '2026-12-15 09:00:00', TIMESTAMP '2026-12-15 16:30:00', TIMESTAMP '2026-12-15 09:00:00', TIMESTAMP '2026-12-15 16:30:00');

-- Move the number generators past the demo data: next DP-005, LJ-000002, DLV-000002.
SELECT setval('personnel_id_seq', 4);
SELECT setval('job_id_seq', 1);
SELECT setval('delivery_id_seq', 1);
