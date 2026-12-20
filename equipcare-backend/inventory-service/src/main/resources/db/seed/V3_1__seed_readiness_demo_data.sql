-- =====================================================================
-- inventory-service: V3_1 - Phase 4 demo data (development only).
-- EQ-VNT-000007 (HOSP-003) is changed into a typical "waiting for biomed" asset:
-- certified clean, but inspection PENDING and calibration EXPIRED. The maintenance team records an
-- inspection PASSED and a calibration VALID, and the asset becomes AVAILABLE.
-- =====================================================================
UPDATE equipment_asset
SET inspection_status   = 'PENDING',
    operational_status  = 'INSPECTION_PENDING',
    sanitization_status = 'CERTIFIED_CLEAN',
    last_sanitized_date = DATE '2026-12-10',
    updated_at          = TIMESTAMP '2026-12-10 10:00:00'
WHERE asset_id = 'EQ-VNT-000007';
