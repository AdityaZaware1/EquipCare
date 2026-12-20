-- =====================================================================
-- inventory-service: V3 - Phase 4 (maintenance & sanitization).
-- Never edit V1 / V2. This file only ADDS things.
-- =====================================================================

-- A maintenance expense remembers which maintenance record (MNT-000004) or ticket it belongs to.
ALTER TABLE expense ADD COLUMN reference_id VARCHAR(30);
