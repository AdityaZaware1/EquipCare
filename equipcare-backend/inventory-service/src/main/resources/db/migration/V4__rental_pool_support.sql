-- =====================================================================
-- inventory-service: V4 - Phase 5 (rental marketplace).
-- Never edit V1 / V2 / V3. This file only ADDS things.
--
-- Two new asset history event types are used from now on: RENTAL_RESERVED and RENTAL_RELEASED.
-- asset_history.event_type is a plain VARCHAR(40) (no CHECK list), so the table needs no change for them;
-- they only exist in the Java enum AssetEventType.
-- =====================================================================

-- rental-service asks "all RENTAL_POOL assets" on every catalog page, so the pool type gets an index.
CREATE INDEX IF NOT EXISTS ix_asset_pool_type ON equipment_asset (pool_type);
