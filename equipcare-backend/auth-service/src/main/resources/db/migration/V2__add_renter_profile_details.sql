-- =====================================================================
-- auth-service: V2 - Phase 5 (renter profile page).
-- Never edit V1. This file only ADDS columns.
-- The renter profile page also shows the organization type and the city.
-- =====================================================================
ALTER TABLE renter_profile ADD COLUMN organization_type VARCHAR(60);
ALTER TABLE renter_profile ADD COLUMN city              VARCHAR(80);
ALTER TABLE renter_profile ADD COLUMN updated_at        TIMESTAMP;
