-- =====================================================================
-- rental-service: V2_1 - Phase 6 demo data (development only).
--
-- One ACTIVE rental, so the extension, return and recall flows can be shown at once:
--   RR-000101 (APPROVED) -> rental RNT-000101 ACTIVE, Patient Monitor RC-000007 / EQ-MON-000107 of HOSP-002,
--   renter EXT-DEMO-01, 2026-12-15 to 2026-12-24 (10 days x 1800 = 18000).
-- Matching rows: inventory-service V5_1 (asset RENTED, custody WITH_RENTER) and logistics-service V1_1
-- (job LJ-000001 COMPLETED, delivery DLV-000001 DELIVERED).
--
-- Ids 101+ are a reserved "demo" block, because developer databases may already hold RR-000003, RNT-000001 ...
-- The sequences are moved past the block (GREATEST keeps a sequence that is already further).
-- =====================================================================

INSERT INTO rental_request (request_id, contract_no, renter_id, renter_name, catalog_item_id, asset_id, hospital_id, facility_name, delivery_address, start_date, end_date, duration_days, daily_rate, rental_cost, security_deposit, status, notes, decision_notes, decided_by, decided_at, created_at, updated_at) VALUES
('RR-000101', 'CNT-000101', 'EXT-DEMO-01', 'Horizon Partner Clinic (Preview)', 'RC-000007', 'EQ-MON-000107', 'HOSP-002', 'Horizon Partner Clinic', 'Flat 301, Green Heights, Pune, Maharashtra - 411014', DATE '2026-12-15', DATE '2026-12-24', 10, 1800, 18000, 9000, 'APPROVED', 'Bedside monitoring for a home-care patient.', 'Approved for home care.', 'EMP-005', TIMESTAMP '2026-12-14 10:00:00', TIMESTAMP '2026-12-13 09:00:00', TIMESTAMP '2026-12-14 10:00:00');

INSERT INTO rental (rental_id, request_id, contract_no, renter_id, renter_name, catalog_item_id, asset_id, hospital_id, facility_name, delivery_address, start_date, end_date, total_cost, status, delivery_job_id, created_at, updated_at) VALUES
('RNT-000101', 'RR-000101', 'CNT-000101', 'EXT-DEMO-01', 'Horizon Partner Clinic (Preview)', 'RC-000007', 'EQ-MON-000107', 'HOSP-002', 'Horizon Partner Clinic', 'Flat 301, Green Heights, Pune, Maharashtra - 411014', DATE '2026-12-15', DATE '2026-12-24', 18000, 'ACTIVE', 'LJ-000001', TIMESTAMP '2026-12-14 10:00:00', TIMESTAMP '2026-12-15 16:30:00');

UPDATE catalog_item SET catalog_status = 'RENTED', updated_at = TIMESTAMP '2026-12-15 16:30:00' WHERE catalog_item_id = 'RC-000007';

SELECT setval('rental_request_id_seq', GREATEST((SELECT last_value FROM rental_request_id_seq), 101));
SELECT setval('contract_no_seq', GREATEST((SELECT last_value FROM contract_no_seq), 101));
SELECT setval('rental_id_seq', GREATEST((SELECT last_value FROM rental_id_seq), 101));
