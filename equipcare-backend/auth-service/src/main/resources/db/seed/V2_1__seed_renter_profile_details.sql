-- =====================================================================
-- auth-service: V2_1 - Phase 5 demo data (development only).
-- Organization type and city for the 3 demo renters (from their addresses / the prototype's renter-profile.json).
-- =====================================================================
UPDATE renter_profile SET organization_type = 'Clinic',        city = 'Pune'      WHERE user_id = 'EXT-DEMO-01';
UPDATE renter_profile SET organization_type = 'Nursing Home',  city = 'Pune'      WHERE user_id = 'EXT-DEMO-02';
UPDATE renter_profile SET organization_type = 'Home Care',     city = 'Bengaluru' WHERE user_id = 'EXT-DEMO-03';
