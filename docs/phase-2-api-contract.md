# Phase 2 — API Contract (Inventory master data)

> Agreement between frontend and backend for Phase 2. General rules from `phase-1-api-contract.md` section 0 still apply
> (camelCase JSON, ISO dates, UPPER_SNAKE enums, common error shape, Bearer token, plain arrays, DB-sequence IDs).
> Business rules are ported from `EquipCare_Updated/shared/core.js` (`Engine.registerEquipmentBatch` ~line 718,
> `reclassifyPool` ~826, `retireAsset` ~842, `setHospitalAssetUsage` ~1177, `evaluateHospitalReserve`, `isMaintenanceBlocked`).
> Read those functions; port the rules, not the bugs.

## 1. Service

| Path prefix (gateway 8080) | Service | Port | Schema |
|---|---|---|---|
| `/api/inventory/**` | inventory-service | 8083 | `inventory` |

inventory-service calls org-service (OpenFeign, forwards the JWT): `GET /api/org/hospitals/{id}` (hospital must exist and be ACTIVE for registration / reclassify / reserves), `POST /api/org/audit-logs`, `POST /api/org/notifications`. Audit/notification failures are logged and never break the main action.

**Roles** (from `RoleConstants`): INV = `ROLE-INV-MGR`, HM = `ROLE-HOSP-MGR`, MAINT, SAN, LOG, ADMIN.
"Staff" = any logged-in role except `ROLE-EXTERNAL`.
**HM is always limited to their own hospital** (`hospitalId` from the JWT): any `hospitalId` query value they send is ignored and replaced with their own; reading another hospital's asset → 403.

## 2. Enums (Java enums, same names in JSON)

- `PoolType`: `FIXED_RESERVE`, `INTERNAL_SHARING`, `RENTAL_POOL`
- `OperationalStatus`: `AVAILABLE`, `RESERVED`, `IN_USE`, `IN_TRANSIT`, `MAINTENANCE`, `INSPECTION_PENDING`, `CALIBRATION_DUE`, `SANITIZATION_PENDING` (new, replaces the prototype's odd "INSPECTION_PENDING after use"), `QUARANTINED`, `RENTED` (new, used from Phase 5 when a rental-pool asset is out with a renter), `RETIRED`, `LOST`
- `MaintenanceStatus`: `CLEARED`, `SCHEDULED`, `IN_PROGRESS`, `OVERDUE`, `REQUIRED`, `NOT_REQUIRED`
- `CalibrationStatus`: `VALID`, `DUE_SOON`, `EXPIRED`, `PENDING`, `NOT_REQUIRED`
- `InspectionStatus`: `PASSED`, `FAILED`, `PENDING`, `NOT_REQUIRED`
- `SanitizationStatus`: `CERTIFIED_CLEAN`, `PENDING_SANITIZATION`
- `AssetCondition`: `EXCELLENT`, `GOOD`, `NEEDS_REPAIR`, `DAMAGED`, `DECOMMISSIONED`
- `CustodyStatus`: `HOSPITAL_CUSTODY`, `CENTRAL_WAREHOUSE`, `IN_TRANSIT_LOGISTICS`, `UNDER_INVESTIGATION`
- `Criticality`: `CRITICAL`, `HIGH`, `MEDIUM`, `LOW`
- `RecordStatus`: `ACTIVE`, `INACTIVE`
- `AssetEventType`: `ASSET_REGISTERED`, `ASSET_UPDATED`, `POOL_RECLASSIFIED`, `ASSET_RETIRED`, `MARKED_IN_USE`, `RELEASED_TO_AVAILABLE`, `RELEASED_FOR_SANITIZATION` (Phase 3+ adds more)
- `ExpenseType`: `ACQUISITION` (Phase 3+ adds `TRANSPORTATION`, `MAINTENANCE`); `CostCenter`: `CENTRAL_CAPEX`
- `UsageAction`: `START_USE`, `RELEASE_AVAILABLE`, `RELEASE_FOR_SANITIZATION`

## 3. Tables (schema `inventory`)

- `equipment_category`: category_id PK (`CAT-CRIT` style kept for seed; new ones `CAT-` + 3 digits), category_name UNIQUE, category_code VARCHAR(5) UNIQUE uppercase (used in asset ids), description, calibration_applicable, maintenance_applicable, default_maintenance_interval_days, default_calibration_interval_days, pool_split_fixed_pct, pool_split_sharing_pct, pool_split_rental_pct (sum 100), status, created_at, updated_at.
- `equipment_model`: model_id PK (`MOD-001`), category_id FK, equipment_name, manufacturer, model_number, description, specifications TEXT, default_lifespan_years, default_maintenance_interval_days, default_calibration_interval_days, status, created_at, updated_at. UNIQUE(manufacturer, model_number).
- `equipment_asset`: asset_id PK (`EQ-{categoryCode}-{6 digits}`, one sequence per table is fine: `EQ-VNT-000011`), model_id FK, serial_number UNIQUE (store as typed; uniqueness check case-insensitive via `lower(serial_number)` unique index), ownership_type (`CENTRAL_ORGANIZATION`), current_hospital_id NULL (null = central warehouse), location_label, pool_type, designated_reserve_hospital_id NULL, operational_status, maintenance_status, calibration_status, inspection_status, sanitization_status, asset_condition, custody_status, maintenance_required, calibration_required, inspection_required, maintenance_interval_days, calibration_interval_days, purchase_date, purchase_cost NUMERIC(12,2), supplier_name, warranty_expiry_date, invoice_reference, last_maintenance_date, next_maintenance_date, last_calibration_date, next_calibration_date, last_inspection_date, last_sanitized_date, current_allocation_id NULL (Phase 3), created_by, created_at, updated_at.
  `isShareable` / `isRentable` / `isEmergencyReserve` are **not stored** — computed from pool_type in the DTO.
- `hospital_reserve`: reserve_id PK (`RES-001`), hospital_id, category_id FK, model_id FK NULL (null = whole category), minimum_quantity, reserve_percentage (0–100), criticality, effective_date, approved_by, status, created_at, updated_at.
- `asset_history`: history_id PK (`HIST-000001`), asset_id FK, event_type, from_hospital_id, to_hospital_id, reference_id, notes, performed_by, event_at TIMESTAMP.
- `expense`: expense_id PK (`EXP-000001`), expense_type, cost_center, asset_id, hospital_id, transfer_id NULL, amount NUMERIC(12,2), currency (from config `app.currency: INR`), expense_date, description, created_at.

Seed (dev, `db/seed`): 8 categories, 11 models, 10 assets, 5 reserves from `EquipCare_Updated/data/*.json` (map field names; `currentLocationId` → location_label, `supplier` → supplier_name, `invoiceDoc` → invoice_reference, `latestInspectionResult`/`inspectionStatus` → inspection_status). One `ASSET_REGISTERED` history row per seeded asset.

## 4. Endpoints (all under `/api/inventory`)

### Categories
| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/categories` | staff | → `CategoryResponse[]` |
| POST | `/categories` | INV | `CategoryRequest` → 201 `CategoryResponse` |
| PUT | `/categories/{categoryId}` | INV | `CategoryRequest` → `CategoryResponse` |

`CategoryRequest`: `{ categoryName, categoryCode, description, calibrationApplicable, maintenanceApplicable, defaultMaintenanceIntervalDays, defaultCalibrationIntervalDays, poolSplitFixedPct, poolSplitSharingPct, poolSplitRentalPct, status }` — code 2–5 letters, saved uppercase, unique; name unique; splits total 100; intervals ≥ 1. `status` optional (default ACTIVE).
`CategoryResponse`: all of the above + `categoryId`, `modelCount`, `assetCount`.

### Models
| GET | `/models?categoryId=` | staff | → `ModelResponse[]` |
|---|---|---|---|
| POST | `/models` | INV | `ModelRequest` → 201 |
| PUT | `/models/{modelId}` | INV | `ModelRequest` |

`ModelRequest`: `{ categoryId, equipmentName, manufacturer, modelNumber, description, specifications, defaultLifespanYears, defaultMaintenanceIntervalDays, defaultCalibrationIntervalDays, status }` — category must exist and be ACTIVE; (manufacturer, modelNumber) unique.
`ModelResponse`: same + `modelId`, `categoryName`, `categoryCode`, `assetCount`.

### Assets
| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/assets` | INV, MAINT, SAN, LOG, ADMIN; HM (own hospital) | query (all optional): `hospitalId` (`CENTRAL` = warehouse), `categoryId`, `modelId`, `poolType`, `operationalStatus`, `condition`, `search` (asset id / serial / equipment name, case-insensitive) → `AssetResponse[]` |
| GET | `/assets/{assetId}` | same | → `AssetResponse` |
| GET | `/assets/{assetId}/history` | same | → `AssetHistoryResponse[]` newest first |
| POST | `/assets/batch` | INV | `RegisterAssetsRequest` → 201 `AssetResponse[]` |
| PUT | `/assets/{assetId}` | INV | `UpdateAssetRequest` → `AssetResponse` |
| POST | `/assets/{assetId}/reclassify` | INV | `ReclassifyRequest` → `AssetResponse` |
| POST | `/assets/{assetId}/retire` | INV | `{ reason }` → `AssetResponse` |
| POST | `/assets/{assetId}/usage` | HM (own hospital) | `UsageRequest` → `AssetResponse` |

`AssetResponse`:
```json
{ "assetId": "EQ-VNT-000001", "modelId": "MOD-001", "equipmentName": "ICU Mechanical Ventilator",
  "manufacturer": "Medtronic", "modelNumber": "Puritan Bennett 980",
  "categoryId": "CAT-CRIT", "categoryName": "Critical Care Equipment", "categoryCode": "VNT",
  "serialNumber": "SN-MED-VNT-1001", "currentHospitalId": "HOSP-001", "locationLabel": "ICU Bay 1",
  "poolType": "FIXED_RESERVE", "designatedReserveHospitalId": "HOSP-001",
  "shareable": false, "rentable": false, "emergencyReserve": true,
  "operationalStatus": "AVAILABLE", "maintenanceStatus": "CLEARED", "calibrationStatus": "VALID",
  "inspectionStatus": "PASSED", "sanitizationStatus": "CERTIFIED_CLEAN", "condition": "EXCELLENT",
  "custodyStatus": "HOSPITAL_CUSTODY", "maintenanceRequired": true, "calibrationRequired": true, "inspectionRequired": true,
  "maintenanceIntervalDays": 90, "calibrationIntervalDays": 180,
  "purchaseDate": "2025-04-12", "purchaseCost": 32000.00, "supplierName": "...", "warrantyExpiryDate": "2028-04-12",
  "invoiceReference": "INV-2025-0001.pdf", "lastMaintenanceDate": "...", "nextMaintenanceDate": "...",
  "lastCalibrationDate": "...", "nextCalibrationDate": "...", "lastInspectionDate": null, "lastSanitizedDate": null,
  "maintenanceBlocked": false, "createdAt": "..." }
```
`maintenanceBlocked` = port of `Engine.isMaintenanceBlocked` (status MAINTENANCE / INSPECTION_PENDING / CALIBRATION_DUE / SANITIZATION_PENDING / QUARANTINED, or a required check not cleared/valid/passed, or calibration date in the past). Hospital names are NOT included: React looks them up from `/api/org/hospitals`.

`RegisterAssetsRequest`:
```json
{ "modelId": "MOD-001", "quantity": 2, "poolType": "INTERNAL_SHARING", "hospitalId": null,
  "locationLabel": "Central Warehouse A", "serialNumbers": ["SN-1", "SN-2"], "conditions": ["EXCELLENT", "GOOD"],
  "purchaseDate": "2026-12-01", "purchaseCost": 32000, "supplierName": "...", "warrantyExpiryDate": null,
  "invoiceReference": "...", "maintenanceRequired": true, "calibrationRequired": true, "inspectionRequired": true,
  "maintenanceIntervalDays": 90, "calibrationIntervalDays": 180,
  "initialInspectionStatus": "PENDING", "initialCalibrationStatus": "PENDING" }
```
Rules: model exists & ACTIVE; quantity 1–`app.registration.max-batch-size` (100); `serialNumbers.length == quantity` and `conditions.length == quantity` (React fills them); serials unique in the batch and in the DB (case-insensitive) → 400 `"Serial number SN-1 already exists"`; `FIXED_RESERVE` needs `hospitalId`; hospital (if given) exists and is ACTIVE; warranty defaults to purchaseDate + `app.registration.default-warranty-days` (1095); intervals default from the model. Initial operational status: inspection required and not PASSED → `INSPECTION_PENDING` (FAILED → `QUARANTINED`); else calibration required and not VALID → `CALIBRATION_DUE`; else `AVAILABLE`. If VALID calibration, next_calibration_date = today + interval. Custody: hospital → `HOSPITAL_CUSTODY`, else `CENTRAL_WAREHOUSE`. Sanitization starts `CERTIFIED_CLEAN`. Per unit: history `ASSET_REGISTERED`; if cost > 0 an `ACQUISITION`/`CENTRAL_CAPEX` expense. Once: audit `EQUIPMENT_REGISTERED`; notification to INV (and MAINT if not AVAILABLE) with `linkPath` `/inventory/equipment` (or `/maintenance/queue`). Everything in ONE transaction.

`UpdateAssetRequest`: `{ locationLabel, condition, supplierName, invoiceReference, warrantyExpiryDate }` → history `ASSET_UPDATED` + audit. Cannot edit RETIRED assets.
`ReclassifyRequest`: `{ poolType, designatedReserveHospitalId, reason }` — not allowed when status is RESERVED, IN_TRANSIT, RENTED, RETIRED, LOST → 400; FIXED_RESERVE needs an ACTIVE hospital; same pool → 400. History `POOL_RECLASSIFIED` + audit.
Retire: not allowed when RESERVED, IN_TRANSIT, RENTED, already RETIRED → 400. Sets `RETIRED` + condition `DECOMMISSIONED`. History + audit. Assets are never deleted.
`UsageRequest`: `{ action, wardLocation, notes }` — asset must be at the HM's hospital, not RENTAL_POOL.
- `START_USE`: requires `AVAILABLE` and `maintenanceBlocked == false` → `IN_USE`, location = wardLocation (required).
- `RELEASE_AVAILABLE`: from `IN_USE` → `AVAILABLE`.
- `RELEASE_FOR_SANITIZATION`: from `IN_USE` → `SANITIZATION_PENDING`, sanitization_status `PENDING_SANITIZATION`, notification to SAN role for that hospital (`linkPath` `/sanitization/queue`).
Each: history event + audit.

### Reserves
| GET | `/reserves?hospitalId=` | INV, ADMIN; HM (own) | → `ReserveResponse[]` |
|---|---|---|---|
| POST | `/reserves` | INV | `ReserveRequest` → 201 |
| PUT | `/reserves/{reserveId}` | INV | `ReserveRequest` |

`ReserveRequest`: `{ hospitalId, categoryId, modelId (nullable), minimumQuantity (≥1), reservePercentage (0–100), criticality, effectiveDate, status }`.
`ReserveResponse`: request fields + `reserveId`, `categoryName`, `equipmentName` (null when whole category), `approvedBy`, and live evaluation: `currentCount` (assets at that hospital matching category/model, not RENTAL_POOL, not RETIRED/LOST), `requiredMinimum` (= max(minimumQuantity, ceil(currentCount × reservePercentage / 100)) — check `evaluateHospitalReserve` and keep its meaning), `violated` (currentCount < requiredMinimum). Phase 3 reuses this evaluation for allocation safety.

### Dashboard
| GET | `/dashboard/summary?hospitalId=` | INV, ADMIN; HM (own) | → `InventorySummaryResponse` |
|---|---|---|---|

```json
{ "totalAssets": 10, "byOperationalStatus": { "AVAILABLE": 6, "IN_USE": 1, "...": 0 },
  "byPoolType": { "FIXED_RESERVE": 4, "INTERNAL_SHARING": 5, "RENTAL_POOL": 1 },
  "byHospital": [ { "hospitalId": "HOSP-001", "assetCount": 4 }, { "hospitalId": null, "assetCount": 2 } ],
  "maintenanceBlockedCount": 2, "reserveViolationCount": 0,
  "alerts": [ { "severity": "WARNING", "title": "Calibration due soon", "detail": "EQ-MON-000002 due 2026-12-24", "linkPath": "/inventory/equipment" } ] }
```
Alerts (port the inventory part of `Engine.getDashboardAlerts`): calibration expired / due within `calibrationWarningDays` (from org settings, fallback config 14), reserve violations, quarantined assets. Counts exclude RETIRED and LOST unless noted.

## 5. Frontend pages in Phase 2

| Route | Page (port of) | Uses |
|---|---|---|
| `/inventory/dashboard` | `inventory-manager/dashboard` | summary (+ hospitals for names), donut/bar charts (port `Charts.donut/bars` as small SVG components `DonutChart`, `BarList`) |
| `/inventory/equipment` | `equipment-inventory` | assets + filters (filters can come from the URL query), `AssetDetailsDrawer` (details, history, Edit, Reclassify, Retire) — build a `Drawer` component |
| `/inventory/equipment/new` | `add-equipment` | categories, models, hospitals; bulk serial helpers (auto-generate, paste list), per-unit condition; inline "+ New Category" / "+ New Model" modals |
| `/inventory/categories-models` | `categories-models` | 3 tabs: Categories, Models, Hospital Reserves (with live evaluation) + add AND edit for each (the prototype had no edit) |
| `/hospital/dashboard` | `hospital-manager/dashboard` (Phase 2 part) | summary for own hospital, reserve status; request/delivery widgets are Phase 3 (show "coming soon" cards) |
| `/hospital/inventory` | `hospital-manager/inventory` | own-hospital assets, Mark In Use / Release / Release for Sanitization |
| `/hospital/reserves` | `hospital-manager/reserves` | own-hospital reserves with evaluation (read-only) |

Add new statuses/labels to `src/constants/statuses.js` (all enums above). New service files: `categoryService.js`, `modelService.js`, `assetService.js`, `reserveService.js`, `inventoryDashboardService.js` (paths in `constants/apiPaths.js`).
