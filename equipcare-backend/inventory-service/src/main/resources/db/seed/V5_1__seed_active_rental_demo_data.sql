-- =====================================================================
-- inventory-service: V5_1 - Phase 6 demo data (development only).
--
-- rental-service's demo rental RNT-000101 (renter EXT-DEMO-01) has the Patient Monitor EQ-MON-000107 of HOSP-002:
-- the asset is RENTED and with the renter. Its owner hospital (current_hospital_id) stays HOSP-002.
-- Matching rows: rental-service V2_1 and logistics-service V1_1 (delivery DLV-000001).
-- =====================================================================

UPDATE equipment_asset
SET operational_status = 'RENTED',
    custody_status = 'WITH_RENTER',
    updated_at = TIMESTAMP '2026-12-15 16:30:00'
WHERE asset_id = 'EQ-MON-000107';

INSERT INTO asset_history (history_id, asset_id, event_type, from_hospital_id, to_hospital_id, reference_id, notes, performed_by, event_at) VALUES
('HIST-' || LPAD(nextval('history_id_seq')::text, 6, '0'), 'EQ-MON-000107', 'RENTAL_RESERVED',   'HOSP-002', 'HOSP-002', 'RR-000101',  'Reserved for rental request RR-000101', 'EXT-DEMO-01', TIMESTAMP '2026-12-13 09:00:00'),
('HIST-' || LPAD(nextval('history_id_seq')::text, 6, '0'), 'EQ-MON-000107', 'RENTAL_DISPATCHED', 'HOSP-002', 'HOSP-002', 'RNT-000101', 'Dispatched to the renter (RNT-000101)', 'EMP-009',     TIMESTAMP '2026-12-15 09:00:00'),
('HIST-' || LPAD(nextval('history_id_seq')::text, 6, '0'), 'EQ-MON-000107', 'RENTAL_DELIVERED',  'HOSP-002', 'HOSP-002', 'RNT-000101', 'Delivered to the renter (RNT-000101)',  'EMP-009',     TIMESTAMP '2026-12-15 16:30:00');
