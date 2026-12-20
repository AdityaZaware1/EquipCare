# Phase 5 — API Contract (Rental marketplace, renter side)

> New **rental-service** (`/api/rental/**`, port 8086, schema `rental`) plus small additions to
> **inventory-service** and **auth-service**. General rules: `phase-1-api-contract.md` section 0.
> Asset enums: `phase-2-api-contract.md`. Port the rules from `EquipCare_Updated/shared/rental-ui.js`
> (`isUnitBookable` ~177, `submitRentalRequest` ~192, cancel ~264, decide ~290) and the renter pages in
> `EquipCare_Updated/external-renter/`. Do NOT port the bugs listed in `docs/01-frontend-analysis.md` §3
> (#11 shared renter profile, #14 cart never cleared, #15/#16 random ids).

## 0. Big design decisions

1. **Every catalog item is a real asset** (owner decision). `catalog_item.asset_id` is required and UNIQUE, and the
   asset must be in pool `RENTAL_POOL`. Name, model, manufacturer, serial, category and owner hospital are **read from
   the asset** (inventory-service); the catalog item only stores the rental terms (rate, deposit, minimum days,
   description, tag, delivery available) and its rental status.
2. **One physical device = one booking at a time.** A catalog item can be requested only when it is bookable. Submitting a
   request reserves it immediately, so two renters can never book the same device (same as the prototype, but enforced
   in a transaction with a row lock / `@Version`).
3. **Readiness comes from inventory.** "Bookable" = catalog item published + catalog status `AVAILABLE` + asset
   `operationalStatus = AVAILABLE` + not `maintenanceBlocked` + `sanitizationStatus = CERTIFIED_CLEAN` + condition
   `EXCELLENT` or `GOOD`. There is no separate rental maintenance or sanitization data (Phase 4 decision).
4. Phase 5 stops at **approval**. Dispatch, OTP delivery, active rental, extension, return and recall are Phase 6.
5. **minRentalPeriod is enforced** (the prototype ignored it): `durationDays >= minRentalDays`, else 400.

## 1. Enums (rental-service)

- `CatalogStatus`: `AVAILABLE`, `RESERVED`, `RENTED`, `RETURN_IN_PROGRESS`, `UNAVAILABLE` (RENTED / RETURN_IN_PROGRESS are set in Phase 6).
- `RentalRequestStatus`: `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED` (+ `RECALLED` in Phase 6).
- `RentalStatus`: `AWAITING_DISPATCH` (Phase 5 creates rentals only in this state; Phase 6 adds `DISPATCHED`, `ACTIVE`, `RETURN_REQUESTED`, `RETURNED_TO_HOSPITAL`, `RETURNED_PENDING_CHECKS`, `RETURNED`).
- `RentalCategory` (display grouping for renters): `IMAGING`, `RESPIRATORY`, `DIAGNOSTIC`, `MOBILITY`, `PATIENT_CARE`, `THERAPY`, `MONITORING`.

## 2. Tables (schema `rental`)

- `catalog_item`: catalog_item_id PK (`RC-000001`), asset_id UNIQUE NOT NULL, hospital_id (owner, copied from asset when published, used for filtering and permission), rental_category, display_name, daily_rate NUMERIC(12,2) > 0, security_deposit NUMERIC(12,2) ≥ 0, min_rental_days INT ≥ 1, delivery_available BOOL, tag, description, catalog_status, published BOOL, version BIGINT (optimistic lock), created_by, created_at, updated_at.
- `cart_item`: cart_item_id BIGSERIAL PK, user_id, catalog_item_id, added_at, UNIQUE(user_id, catalog_item_id).
- `rental_request`: request_id PK (`RR-000001`), contract_no UNIQUE (`CNT-000001`, from a sequence), renter_id, catalog_item_id, asset_id, hospital_id, facility_name, delivery_address, start_date, end_date, duration_days, daily_rate (snapshot), rental_cost, security_deposit (snapshot), status, notes, decision_notes, decided_by, decided_at, created_at, updated_at.
- `rental`: rental_id PK (`RNT-000001`), request_id UNIQUE, contract_no UNIQUE, renter_id, catalog_item_id, asset_id, hospital_id, facility_name, delivery_address, start_date, end_date, total_cost, status, created_at, updated_at. (Phase 6 adds extension / return / recall tables.)

Seed:
- **inventory-service V4_1 seed**: add the rental categories/models needed and RENTAL_POOL assets for the prototype catalog (`EquipCare_Updated/data/rental-catalog.json`, 8 items: same names, manufacturers, models, serials, owner hospitals), all ready (AVAILABLE, cleared, valid, passed, CERTIFIED_CLEAN, GOOD). Use explicit ids that follow the existing pattern and move the sequences past them. The existing central `EQ-VNT-000012` stays unpublished (shows that an inventory manager can register rental units that a hospital has not published yet).
- **rental-service V1_1 seed**: 8 published catalog items linked to those assets (rates, deposits, min days, tags, descriptions from the JSON), the renter cart for `EXT-DEMO-01` (1 item), and 2 requests (one PENDING for MCGH, one REJECTED) for the demo renter. Nothing APPROVED (Phase 6 data comes later).

## 3. inventory-service additions (`/api/inventory`)

| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/rental-pool/assets?hospitalId=` | any logged-in user (incl. EXT) | → `RentalAssetView[]`: only RENTAL_POOL, not RETIRED/LOST: `{ assetId, modelId, modelName, manufacturer, categoryName, serialNumber, hospitalId, operationalStatus, maintenanceBlocked, sanitizationStatus, condition, lastSanitizedDate, nextCalibrationDate, nextMaintenanceDate }` (no costs, invoices or supplier) |
| GET | `/rental-pool/assets/{assetId}` | any logged-in user | → `RentalAssetView` (404 if not RENTAL_POOL) |
| POST | `/assets/{assetId}/rental-status` | HM, EXT (called by rental-service with the forwarded JWT) | `{ action: "RESERVE" \| "RELEASE", referenceId }` → `AssetResponse` |

Rental-status rules: asset must be RENTAL_POOL. `RESERVE`: asset must be AVAILABLE and pass readiness → status `RESERVED`, history `RENTAL_RESERVED`. `RELEASE`: asset must be RESERVED → `AssetReadinessService.recomputeOperationalStatus` (normally AVAILABLE), history `RENTAL_RELEASED`. Otherwise 400 with a clear message. (Phase 6 adds `MARK_RENTED` and `MARK_RETURNED`.) Add the two `AssetEventType` values in a V4 migration.

## 4. auth-service additions (`/api/auth`)

| GET | `/me/profile` | EXT | → `RenterProfileResponse { userId, fullName, email, phone, organizationName, organizationType, address, city }` |
|---|---|---|---|
| PUT | `/me/profile` | EXT | `{ fullName, phone, organizationName, organizationType, address, city }` (email not editable) → `RenterProfileResponse`. Updates only the caller's own row (fixes prototype bug #11). |

Use the existing `renter_profile` columns; if a column is missing, add it in a new Flyway file (never edit V1).

## 5. rental-service endpoints (`/api/rental`)

rental-service calls inventory-service (rental-pool assets, rental-status) and org-service (hospitals for names, audit, notifications) with OpenFeign, forwarding the JWT.

### Catalog
| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/catalog?category=&hospitalId=&bookableOnly=&search=` | EXT, HM, INV, ADMIN | → `CatalogItemResponse[]` (EXT sees only published items; HM sees all of own hospital + published of others) |
| GET | `/catalog/{catalogItemId}` | EXT, HM, INV, ADMIN | → `CatalogItemResponse` |
| GET | `/catalog/publishable-assets` | HM | → `RentalAssetView[]`: RENTAL_POOL assets at the HM's hospital that are not in the catalog yet |
| POST | `/catalog` | HM (asset at own hospital) | `{ assetId, rentalCategory, displayName, dailyRate, securityDeposit, minRentalDays, deliveryAvailable, tag, description }` → 201. 400 if asset not RENTAL_POOL / already listed |
| PUT | `/catalog/{catalogItemId}` | HM (own) | same fields except assetId → `CatalogItemResponse` (rate changes do not affect existing requests: they hold a snapshot) |
| POST | `/catalog/{catalogItemId}/publish` · `/unpublish` | HM (own) | → `CatalogItemResponse`. Unpublish is refused (400) while catalog_status is not AVAILABLE |

`CatalogItemResponse`: `{ catalogItemId, assetId, displayName, rentalCategory, hospitalId, hospitalName, hospitalCode, modelName, manufacturer, serialNumber, dailyRate, securityDeposit, minRentalDays, deliveryAvailable, tag, description, catalogStatus, published, bookable, notBookableReasons: string[], condition, sanitizationStatus, lastSanitizedDate, nextCalibrationDate, nextMaintenanceDate, inCart (for EXT) }`. Asset fields come from the inventory rental-pool call (one call per list, not one per item). If inventory is down, the list returns items with `bookable=false` and reason "Readiness check unavailable" (do not fail the whole page).

### Cart (EXT, own only)
| GET | `/cart` | → `CatalogItemResponse[]` |
|---|---|---|
| POST | `/cart` | `{ catalogItemId }` → 201 (409-style 400 "Already in cart" if duplicate; published items only) |
| DELETE | `/cart/{catalogItemId}` | → 204 |

### Rental requests
| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/requests?status=` | EXT (own), HM (own hospital), INV, ADMIN | → `RentalRequestResponse[]` newest first |
| GET | `/requests/{requestId}` | same visibility (403 otherwise) | → `RentalRequestResponse` |
| POST | `/requests` | EXT | `{ catalogItemId, startDate, endDate, facilityName, deliveryAddress, notes }` → 201 |
| POST | `/requests/{requestId}/cancel` | EXT (own, PENDING only) | `{ reason (optional) }` → `RentalRequestResponse` |
| POST | `/requests/{requestId}/decision` | HM of the owning hospital (PENDING only) | `{ approve: boolean, notes }` → `RentalRequestResponse` (notes required when rejecting) |

Submit rules (one `@Transactional`): item must be bookable (re-checked from inventory, 400 with the reasons); startDate ≥ today; endDate ≥ startDate; `durationDays = endDate − startDate + 1` (inclusive; the prototype used a rounded difference, document the choice in code); `durationDays ≥ minRentalDays` and ≤ `app.rental.max-days` (config, 90); renter may have at most `app.rental.max-pending-per-renter` (config, 5) PENDING requests. Cost = durationDays × dailyRate (BigDecimal). Catalog status → `RESERVED`; inventory `RESERVE`; if inventory refuses, roll back and return its message. Remove the item from the renter's cart (fixes bug #14). Notification to the owning hospital's HM (`targetHospitalId` set, link `/hospital/rental-requests`). Audit `RENTAL_REQUESTED`.

Cancel / reject: catalog status → `AVAILABLE`; inventory `RELEASE`; notification (reject → the renter, by `targetUserId`, link `/renter/requests`; cancel → owning HM). Audit `RENTAL_CANCELLED` / `RENTAL_REJECTED`.

Approve: request `APPROVED`, decided_by/at; create `rental` with status `AWAITING_DISPATCH`; catalog stays `RESERVED` (asset stays RESERVED). Notifications: renter ("Rental approved — contract CNT-…"), LOGISTICS role (no target hospital, link `/logistics/dashboard`, "Rental delivery to schedule" — the delivery job itself comes in Phase 6). Audit `RENTAL_APPROVED`.

`RentalRequestResponse`: all columns in camelCase + `displayName`, `hospitalName`, `renterName`, `rentalId` (when approved). `renterName` is a `renter_name` snapshot column on `rental_request`, filled at submit time from the caller's name (JWT or `/api/auth/me`), so lists need no extra calls.

### Rentals (read-only in Phase 5)
| GET | `/rentals?status=` | EXT (own), HM (own hospital), INV, ADMIN, LOG | → `RentalResponse[]` |
|---|---|---|---|
| GET | `/rentals/{rentalId}` | same | → `RentalResponse` |

### Dashboards
| GET | `/dashboard/renter-summary` | EXT | → `{ pendingRequests, approvedRequests, activeRentals, cartCount, recentRequests: [max 5] }` |
|---|---|---|---|
| GET | `/dashboard/hospital-summary` | HM | → `{ catalogItems, publishedItems, bookableItems, reservedItems, pendingRequests, awaitingDispatch }` |

## 6. Gateway and roles

- Gateway route `/api/rental/**` → `${RENTAL_SERVICE_URL:http://localhost:8086}`.
- Add RoleConstants combos as needed (keep existing ones), e.g. `IS_EXTERNAL_RENTER`, `IS_CATALOG_VIEWER`, `IS_RENTAL_VIEWER`.

## 7. Frontend pages in Phase 5

| Route | Page (port of) | Notes |
|---|---|---|
| `/renter/dashboard` | `external-renter/dashboard` | renter-summary KPIs, recent requests, quick links |
| `/renter/catalog` | `catalog-preview` | card grid, filters (category, hospital, bookable only, search), "Add to cart", "View details", a "Certificates" button that shows readiness (last sanitized, next calibration/maintenance) |
| `/renter/catalog/:catalogItemId` | `equipment-details` | details + cost calculator (days × rate, deposit shown separately, minimum days hint) + request form (start, end, facility, delivery address, notes). Show `notBookableReasons` when not bookable |
| `/renter/requests` | `my-requests` | list + status filter + cancel PENDING |
| `/renter/requests/:requestId` | `request-details` | detail + timeline (Submitted → Decision → Awaiting dispatch) + cancel |
| `/renter/profile` | `profile-cart` | profile form (`/api/auth/me/profile`) + cart list (remove, "Request" → details page) |
| `/hospital/rental-requests` | `hospital-manager/rental-requests` | pending + decided requests for own hospital, Approve / Reject modal (notes) |
| `/hospital/rental-catalog` | (new) | own hospital's catalog items: KPIs from hospital-summary, list with bookable badge + reasons, "List an asset" modal (publishable assets → rental terms), edit terms, publish / unpublish |

Add `/hospital/rental-catalog` to the Hospital Manager menu (Branch External Rentals group). New services: `catalogService.js`, `cartService.js`, `rentalRequestService.js`, `rentalService.js`, `renterProfileService.js`, `rentalDashboardService.js`.
