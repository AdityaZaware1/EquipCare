-- =====================================================================
-- inventory-service: V5 - Phase 6 (rental delivery and return).
-- Never edit V1 ... V4. This file only ADDS things.
--
-- New values used from now on (all stored in plain VARCHAR columns, so no table change is needed):
--   custody_status WITH_RENTER; asset_history event types RENTAL_DISPATCHED, RENTAL_DELIVERED, RENTAL_RETURNED.
-- =====================================================================

-- The asset history page and the rental hook read the history of one asset; this index keeps that fast.
CREATE INDEX IF NOT EXISTS ix_asset_history_asset ON asset_history (asset_id);
