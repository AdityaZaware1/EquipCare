# EquipCare — Frontend Analysis & React Migration Plan

Analyst: senior frontend review (read-only). No project files were changed.
Project root: `C:\Users\sambh\Downloads\Equipcare Sathwik version 4.0_1\EquipCare_Updated` (paths below are relative to it).

---

## 0. Big picture in one paragraph

The app is a set of static HTML pages, about 15,000 lines in total. Every role page is the same **17-line HTML skeleton** (`<div id="app-shell">` plus the scripts `seed-data.js → core.js → shell.js → [rental-ui.js] → page.js`). The page JS calls `Shell.init({requiredRole, navId, pageTitle})`, which draws the sidebar, header, modal and drawer. The page then writes `ctx.main.innerHTML` with template strings and wires `onclick` handlers. All data lives in one JSON object in `localStorage['equipcare_db_v6']`, seeded from `shared/seed-data.js` (a copy of `data/*.json`; the JSON files are **never fetched**). Business rules live in `shared/core.js` (`Engine`, internal equipment sharing) and `shared/rental-ui.js` (`RentalUI`, external rentals). In practice there are **two separate equipment systems**:

| | Internal sharing | External rental |
|---|---|---|
| Entity | `equipment-assets` (10 seed rows) | `rental-catalog` (8 seed rows) |
| ID style | `assetId: "EQ-VNT-000001"` | `id: "EQ001"` |
| Status style | `UPPER_SNAKE` (`AVAILABLE`, `IN_TRANSIT`) | `Title Case` text (`Available`, `Active Rental`, `Pending Maint & Sanitization`) |
| Category | FK `modelId → categoryId` | free text `category: "Imaging"` |
| Logic file | `core.js` Engine | `rental-ui.js` RentalUI |
| Maintenance | `maintenance-records` | `rental-maintenance` |
| Delivery | `transfers` | `logistics-requests` + `logistics-deliveries` (OTP) |

This split is the single most important thing to fix when designing the Spring Boot backend and the React data layer.

---

## 1. Page inventory per role

Legend: **R** = reads, **W** = writes. Entity names match the `localStorage` keys.

### 1.0 Public / Auth (root)

| Page | Files | What it shows | Actions | R / W |
|---|---|---|---|---|
| Landing | `index.html` (549 lines, inline `<style>` and `<script>`) | Hero, motto, features, public rental catalog preview, "portals per role" | Links to sign in / sign up | R `rental-catalog` |
| Sign in | `signin.html`, `login.js`, `login.css` | User ID or email + password form | Login → redirect to `ROLE_HOME[role]` | R `employees`, `roles`; W `sessionStorage` |
| Sign up | `signup.html`, `signup.js` | External renter registration (name, org, email, phone, address, password, terms) | `Auth.registerExternalRenter` | W `employees`, `renter-profile` |

### 1.1 Group Admin (`group-admin/`, 6 pages; each has its own .html/.css/.js)

| Page | What it shows | Actions | R / W |
|---|---|---|---|
| `dashboard` | KPIs (hospitals, roles, employees, audit count), hospital table, employee-role mapping | Links only | R `hospitals, roles, employees, audit-logs` |
| `hospitals` | Branch table (code, name, city/state, contact, status) | Create branch, Edit, toggle ACTIVE/INACTIVE | R/W `hospitals` |
| `roles` | Roles table including the permissions list | Create/Edit role (name, description, status). **Permissions cannot be edited**; a new role gets `permissions: []` | R/W `roles` |
| `employees` | Employee table | Create employee (name, email, phone, role, hospital, demo password), toggle ACTIVE/INACTIVE | R `roles, hospitals`; R/W `employees` |
| `policies` | Read-only key/value view of `settings` | **None** (role has `MANAGE_SETTINGS` but there is no edit UI) | R `settings` |
| `audit-logs` | Audit table (id, time, actor, action, entity, summary) | None | R `audit-logs` |

### 1.2 Inventory Manager (`inventory-manager/`, 8 pages; each has its own .html/.css/.js)

| Page | What it shows | Actions | R / W |
|---|---|---|---|
| `dashboard` | KPIs, operational-status donut, pool-distribution bars, hospital custody summary, alerts (`Engine.getDashboardAlerts`), recent audit | Alert links | R `equipment-assets, equipment-requests, hospitals, audit-logs, hospital-reserves, transfers` |
| `equipment-inventory` | Registry with 6 KPIs and filters (search, category, hospital, pool, status, maint, cal, condition). Filters are prefilled from the query string | Details → shared asset drawer (Edit location/condition/supplier, Reclassify pool, Retire) | R `equipment-assets, categories, hospitals`; W via drawer |
| `add-equipment` (296 lines JS, the largest IM page) | Bulk registration form: model, qty 1–100, pool, hospital/CENTRAL, cost, supplier, warranty, maint/cal/insp flags, per-unit serials (auto-generate, paste CSV) and conditions | `Engine.registerEquipmentBatch`; inline "+ New Category" and "+ New Model" | R `models, categories, hospitals, assets`; W `equipment-assets, asset-history, maintenance/calibration/inspection-records, expenses, audit-logs, notifications`, `equipment-categories`, `equipment-models` |
| `categories-models` | 3 tabs: Categories, Models, Hospital Reserves (with live floor check) | Add category, Add model, Add reserve rule. **No edit or delete** | R/W `equipment-categories, equipment-models, hospital-reserves` |
| `requests` | Request list with 6 KPIs; "Review & Match" modal lists eligible stock grouped by source hospital, with reserve headroom | Approve (pick asset IDs) → auto-creates allocation + transfer; Reject; Mark Awaiting Availability. Deep link `?openRequestId=` | R `equipment-requests`; W via `Engine.processRequestDecision` |
| `allocations` | Allocation table | Details; Cancel allocation / release hold (`Engine.cancelAllocation`) | R `allocations, transfers` |
| `transfers` | Transfer supervision, 6 status KPIs | Track → transfer drawer (read-only) | R `transfers` |
| `readiness` | Safety readiness KPIs, filter (BLOCKED, CAL_OVERDUE, CAL_DUE_SOON, MAINTENANCE, INSP_PEND, CLEARED), plus a list of rental maintenance tickets | View details, Inspect certs | R `equipment-assets, rental-maintenance` |

### 1.3 Hospital Manager (`hospital-manager/`, 9 pages; 5 have their own .js, 4 use inline `<script>`)

| Page | Files | What it shows | Actions | R / W |
|---|---|---|---|---|
| `dashboard` | own css/js (180 lines) | Branch KPIs, deliveries waiting for receipt, maintenance tickets | + Request Equipment (**copy of the requests page modal**), Confirm/Reject receipt (**copy of the deliveries page**), + Raise Maintenance Ticket (only for **rental-catalog** units, not internal assets) | R `equipment-assets, equipment-requests, models, transfers, rental-catalog, rental-maintenance`; W `rental-maintenance` |
| `inventory` | own (175) | Branch custody table + KPIs, status filter | Mark In Use (ward), Stop Using → release to AVAILABLE or release for sanitization (`Engine.setHospitalAssetUsage`) | R/W `equipment-assets` |
| `reserves` | own (21) | Branch reserve floors with live evaluation | None (read-only) | R `hospital-reserves` |
| `requests` | own (52) | My hospital's requests | Submit request (model, qty, priority, purpose, required-by) | W `equipment-requests` |
| `deliveries` | own (49) | Incoming transfers | Confirm receipt / Reject (quarantine) | W via `Engine.confirmHospitalReceipt` |
| `rental-requests` | inline (155) | Branch rental requests with filter | View, Approve, Reject (`RentalUI.decideHospitalRentalRequest`), Export CSV | R/W `rental-requests` (+ history, logistics) |
| `rental-history` | inline (195) | Rental contracts, recall requests | Recall equipment (reason, urgency), view certificate | R `rental-history, rental-catalog, recall-requests`; W via `RentalUI.recallEquipment` |
| `returns` | inline (136) | Return queue | Confirm receipt at hospital (routes to maintenance + sanitization), Release Available (manual) | R/W `return-requests, rental-catalog` |
| `reports` | inline (74) | Rental KPIs (revenue, utilization), category and status bars | Export catalog CSV | R `rental-catalog, rental-requests, rental-history` |

### 1.4 Maintenance Team (`maintenance-team/`, 5 pages; 4 have their own .js, `certificates` is inline)

| Page | What it shows | Actions | R / W |
|---|---|---|---|
| `dashboard` | KPIs, blocked internal assets, rental/post-return tickets, returned units waiting | Links | R `equipment-assets, rental-maintenance, rental-catalog` |
| `maintenance-queue` (276 lines JS, the largest) | Internal work orders, unit clearance, rental fleet units waiting, stakeholder tickets | Record outcome (MAINTENANCE / CALIBRATION / INSPECTION) → `Engine.recordMaintenanceOutcome`; Certify rental unit → `RentalUI.performMaintenanceCertification`; Run Auto-Scheduler | R/W `equipment-assets, maintenance-records, rental-maintenance, rental-catalog` |
| `calibration` | Calibration KPIs and table, filter (ALL/NEED_ACTION/VALID/EXPIRED) | Calibrate & certify (result VALID/EXPIRED..., cert no.) | W `calibration-records`, asset |
| `inspections` | Inspection KPIs and table | Conduct inspection PASSED/FAILED | W `inspection-records`, asset |
| `certificates` (inline) | **Rental catalog only**: maintenance certificate per unit | Issue certificate (condition Good/Fair/Bad), Inspect docs | W `rental-catalog, rental-maintenance` |

### 1.5 Sanitization Team (`sanitization-team/`, 3 pages; **all inline**, no css/js files)

| Page | What it shows | Actions | R / W |
|---|---|---|---|
| `dashboard` | KPIs, pending requests + returned units, recent certificates | View certificate | R `sanitization-requests, sanitization-records, rental-catalog, equipment-assets` |
| `sanitization-queue` (219) | 3 sections: rental fleet status, post-return/renter requests, internal assets | Sanitize & certify rental unit (`RentalUI.performSanitization`: protocol, condition, notes); Sanitize & clear internal asset (`Engine.recordSanitizationOutcome`); Run Auto-Scheduler | W `sanitization-records, sanitization-requests, rental-catalog, equipment-assets` |
| `certificates` | Issued certificates registry | View certificate | R `sanitization-records` |

### 1.6 Logistics Team (`logistics-team/`, 9 pages; 3 have their own js, 6 inline)

| Page | Files | What it shows | Actions | R / W |
|---|---|---|---|---|
| `dashboard` | own | KPIs, internal transfer orders, rental logistics queue | Accept, Dispatch, Mark Delivered (hardcoded `transportCost: 160`), Exception | W `transfers` via `Engine.updateTransferLogistics` |
| `transfer-orders` | own | All transfers | Accept & Schedule, Dispatch, Mark Delivered | same |
| `in-transit` | own | In-transit + exceptions | Deliver, Lost / Exception | same |
| `scheduled-deliveries` | inline | Rental delivery + return-pickup queue | Link to view-request | R `logistics-requests` |
| `view-request` | inline (not in sidebar) | Pickup/destination, driver picker | Assign driver + vehicle + ETA → creates delivery + OTP → redirect to track-otp | W via `RentalUI.assignLogisticsDispatch` |
| `active-deliveries` | inline | Active deliveries | Link to track-otp | R `logistics-deliveries` |
| `track-otp` | inline (not in sidebar) | Timeline (Packed→Shipped→In Transit→Reached→Delivered), OTP box, notes | Advance stage / click step (direct `Store.update`), Verify OTP → `RentalUI.completeDeliveryWithOtp`, Save notes | R/W `logistics-deliveries` |
| `reports` | inline | KPIs, status distribution, monthly trend | Export CSV | R `logistics-requests, logistics-deliveries` |
| `support-tickets` | inline | Support tickets | Mark resolved | R/W `logistics-support` |

### 1.7 External Renter (`external-renter/`, 12 pages; **all inline scripts**)

| Page | Sidebar? | What it shows | Actions | R / W |
|---|---|---|---|---|
| `dashboard` | yes | KPIs (active rentals, pending, tickets, cart), recent requests | Links | R `rental-requests, rental-history, rental-maintenance, renter-cart` |
| `catalog-preview` | yes | Catalog grid with filters (status, condition), pagination | Add to cart, Certificate & history, open details | R `rental-catalog`; W `renter-cart` |
| `equipment-details` | no (`?id=`) | Unit details, cost calculator | Add to cart, Submit rental request (start, end, facility, notes) | W `rental-requests, rental-catalog, notifications` |
| `my-requests` | yes | My requests with filter | Cancel a pending request | W `rental-requests, rental-catalog` |
| `request-details` | no (`?id=`) | Request detail | Cancel, link to extend or raise maintenance | R `rental-requests, rental-history, rental-catalog` |
| `rental-history` | yes | My contracts | Links: extend, return, raise maintenance, raise sanitization | R `rental-history` (runs the sync functions) |
| `rental-extension` | no (`?id=`) | Extension form | Submit extension. **Applied immediately, with no hospital approval** | W `rental-requests, rental-history, notifications` |
| `return-request` | no (`?rhId=`) | Return form (preferred date, location, reason) | Schedule return pickup | W via `RentalUI.scheduleReturnPickup` |
| `raise-maintenance` | no (`?rhId=`/`?reqId=`) | Ticket form + status timeline | Submit ticket | W `rental-maintenance` |
| `raise-sanitization` | no (`?rhId=`) | Cleaning request form | Submit | W `sanitization-requests` |
| `maintenance-history` | yes | My tickets | View, submit feedback (rating + text) | R/W `rental-maintenance` |
| `profile-cart` | yes | Profile + cart | Edit profile, remove from cart | R/W `renter-profile, employees, renter-cart` |

---

## 2. Shared pieces

### 2.1 `shared/core.js` (1,500 lines) → exposes `window.EquipCare`
- **Constants**: `STORAGE_KEY`, `SESSION_KEY`, `ROLE_HOME` (role → dashboard path), `ENTITY_KEYS` (entity → primary-key field; 33 entities).
- **Helpers**: `TODAY`, `NOW_ISO`, `addDays`, `esc` (HTML escape), `nextId(prefix, list, field, pad)` (max+1 ID), `sha256Hex` (fake fallback when `crypto.subtle` is unavailable).
- **Store** (fake database): `getDb` (loads/merges seed), `_save`, `reload`, `resetDemo`, `validateDelete` (no delete of assets with history or of completed transfers), `create/update/remove`, `batch(ops)` (a "transaction"; supports only `create | createMany | update | delete`), `exportEntityJson`, `importFullJson`. → In React this becomes **REST calls**. `batch` maps to one `@Transactional` service method in Spring.
- **Auth**: `getCurrentUser/Role/Hospital`, `hasPermission`, `assertPermission`, `assertRole`, `registerExternalRenter`, `login` (also accepts a **plaintext** password match), `demoLogin`, `logout`, `getHomePath`. → Becomes Spring Security + JWT + `AuthContext`.
- **Lookups**: `hospital(id)` (`null`/`'CENTRAL'` → virtual "Central Storage Hub"), `hospitalName`, `model`, `category`, `employee`, `employeeName`, `role`.
- **UI helpers**: `pill`, `statusPill` (UPPER_SNAKE → label + colour; ~50 statuses), `showToast`, `openModal/closeModal`, `openDrawer/closeDrawer`, `openAssetDetailsDrawer` (3 tabs + edit/reclassify/retire), `openTransferDetailsDrawer`.
- **Charts**: `donut(segments, label, sub)` (SVG), `bars(items)` (CSS bars). No chart library is needed.

### 2.2 Engine business rules (internal sharing), `core.js` lines 561–1284

**Asset fields that matter**: `operationalStatus`, `poolType`, `maintenanceStatus`, `calibrationStatus`, `inspectionStatus`, `sanitizationStatus`, `condition`, `custodyStatus`, `currentHospitalId` (`null` = central), `currentAllocationId`, plus `*Required` flags and `next*Date` fields.

- `operationalStatus`: AVAILABLE, RESERVED, IN_USE, IN_TRANSIT, MAINTENANCE, INSPECTION_PENDING, CALIBRATION_DUE, QUARANTINED, RETIRED, LOST
- `poolType`: FIXED_RESERVE, INTERNAL_SHARING, RENTAL_POOL ("Future Rental (Disabled)", **not linked to rental-catalog**)
- `custodyStatus`: CENTRAL_WAREHOUSE, HOSPITAL_CUSTODY, IN_TRANSIT_LOGISTICS, UNDER_INVESTIGATION
- `calibrationStatus`: VALID, DUE_SOON, EXPIRED, PENDING, NOT_REQUIRED. `inspectionStatus`: PASSED, FAILED, PENDING. `maintenanceStatus`: CLEARED, SCHEDULED, IN_PROGRESS, OVERDUE, REQUIRED. `condition`: EXCELLENT, GOOD, NEEDS_REPAIR, DAMAGED, DECOMMISSIONED. `sanitizationStatus`: "Certified Clean" / "Pending Sanitization" (Title Case, mixed into UPPER fields).

**Rules**
1. **Eligibility for sharing** (`getAssetEligibility`). The asset must pass all of these: hospital ACTIVE, not FIXED_RESERVE/emergency, not RENTAL_POOL, status AVAILABLE, maintenance CLEARED (if required), calibration not EXPIRED/PENDING/past due (if required), inspection PASSED (if required), condition not NEEDS_REPAIR/DAMAGED/DECOMMISSIONED, sanitization Certified Clean.
2. **Reserve floor** (`evaluateHospitalReserve`): `requiredMin = max(minimumQuantity, ceil(total * reservePercentage / 100))`. Taking assets from a source hospital is blocked if the usable count left would fall below the floor. `searchEligibleStockForRequest` groups eligible stock by source (CENTRAL first, then by distance) and shows `safeMaxPick`.
3. **Registration** (`registerEquipmentBatch`): qty 1–100, serial numbers unique (in DB and in batch), FIXED_RESERVE needs a hospital. Asset ID is `EQ-<categoryCode>-NNNNNN`. Initial status: inspection FAILED → QUARANTINED; inspection pending → INSPECTION_PENDING; calibration not VALID → CALIBRATION_DUE; otherwise AVAILABLE. Auto-creates maintenance/calibration/inspection records, history, ACQUISITION expense, audit log and notification.
4. **Reclassify pool** (not while RESERVED/IN_TRANSIT/RETIRED/LOST). **Retire** (not RESERVED/IN_TRANSIT; sets RETIRED + DECOMMISSIONED; assets are never deleted).
5. **Request → Allocation → Transfer → Receipt**:
   - Request `status`: `PENDING` → (`REJECTED` | `AWAITING_AVAILABILITY` | `PARTIALLY_APPROVED` | `APPROVED`). `fulfilledQuantity` tracks partial fills. Only `requestItems[0]` is ever used.
   - Approve: picked assets are grouped by source. Each source gets one **Allocation** (`PENDING_DISPATCH`) and one **Transfer** (`PENDING_LOGISTICS`). Assets → `RESERVED`.
   - Logistics `SCHEDULE_PICKUP`: transfer `PENDING_LOGISTICS → PICKUP_SCHEDULED`.
   - `DISPATCH` (from PENDING_LOGISTICS or PICKUP_SCHEDULED; blocked if calibration expired, maintenance not cleared, inspection not passed or not clean): transfer and allocation → `IN_TRANSIT`; assets → `IN_TRANSIT` / custody `IN_TRANSIT_LOGISTICS`.
   - `DELIVER` (must be IN_TRANSIT): transfer → `DELIVERED`, allocation → `DELIVERED_PENDING_RECEIPT`, optional TRANSPORTATION expense.
   - `EXCEPTION`: transfer and allocation → `EXCEPTION`. If `exceptionType: LOST`, assets → `LOST` / `UNDER_INVESTIGATION` and the request fulfilment is reverted.
   - Hospital `confirmHospitalReceipt` (only the destination manager, only when DELIVERED). Accept: transfer → `RECEIVED`, allocation → `COMPLETED`, assets move to the destination as `AVAILABLE`/`HOSPITAL_CUSTODY` (ownership stays central, no auto-return). Reject: transfer and allocation → `EXCEPTION`, assets → `QUARANTINED` + inspection FAILED + DAMAGED, a CORRECTIVE maintenance record is created, and fulfilment is reverted.
   - `cancelAllocation`: before dispatch (no transfer or PENDING_LOGISTICS/ASSIGNED/PICKUP_SCHEDULED), assets → AVAILABLE, allocation and transfer → `CANCELLED`, fulfilment reverted. After dispatch → `EXCEPTION`.
6. **Maintenance / Calibration / Inspection** (`recordMaintenanceOutcome`, ROLE-MAINT only) writes a record, then **recomputes operationalStatus** in this priority order (skipped if RESERVED/IN_TRANSIT/IN_USE/RETIRED/LOST): inspection FAILED → QUARANTINED; inspection PENDING → INSPECTION_PENDING; maintenance not CLEARED → MAINTENANCE; calibration expired → CALIBRATION_DUE; not clean → INSPECTION_PENDING; otherwise AVAILABLE. Calibration VALID sets next date = today + model interval. Maintenance cost > 0 creates a MAINTENANCE expense.
7. **Sanitization** (`recordSanitizationOutcome`, ROLE-SANITIZATION): sets "Certified Clean" + cert `SAN-YYYY-NNNN`, then runs the same recompute.
8. **Branch usage** (`setHospitalAssetUsage`, custody manager only): `START_USE` (AVAILABLE + all safety checks) → IN_USE. `RELEASE_AVAILABLE`: IN_USE → AVAILABLE. `RELEASE_FOR_SANITIZATION`: IN_USE → INSPECTION_PENDING + "Pending Sanitization" + notifies the sanitization team.
9. **Dashboard alerts**: urgent/high open requests, calibration overdue/due soon (`settings.calibrationWarningDays`, default 14), maintenance blocked, reserve below floor, transfers awaiting receipt.
10. Every mutation also writes `audit-logs`, `asset-history` and `notifications` (targeted by `targetRoles`, `targetHospitalId`, `linkView`).

### 2.3 `shared/rental-ui.js` (1,551 lines) → `EquipCare.RentalUI` (external rental workflow)

Helpers: `formatINR`, `formatDate`, `statusPill` (Title Case → colour by keyword lists), `nextId(entity, prefix)`, `getIcon`, `renderStars`, `exportCSV`, `paginate`, `renderPagination`, `isUnitBookable` (status Available + Certified Clean + maintenance Certified + condition not Bad + `isRentable !== false`). Modals: certificate, maintenance ticket, internal work order.

**Rental lifecycle (status strings exactly as in code)**
1. Renter `submitRentalRequest` → request `Pending`, catalog `Reserved`, notifies the owning hospital. Cost = days × dailyRate; random `contractId`.
2. `cancelRentalRequest` (only when Pending) → `Cancelled`, catalog back to `Available`.
3. Hospital `decideHospitalRentalRequest`: Reject → `Rejected` (catalog `Available`). Approve → request `Approved`, creates **rental-history** `Awaiting Dispatch` and a **logistics-request** `{requestType:'Delivery', status:'Pending Assignment'}`.
4. Logistics `assignLogisticsDispatch` → logistics-request `Assigned`, creates **logistics-delivery** `In Transit`, stage 3, **6-digit OTP**. History → `Dispatched (In Transit)`; driver `Busy`.
5. `completeDeliveryWithOtp` (OTP must match) → delivery `Delivered`, stage 5, `otpVerified`; logistics-request `Completed`. Outbound: catalog `Rented`, history `Active Rental`. Return: return-request `Delivered to Hospital`, history `Returned to Hospital`, catalog `Returned Pending Hospital Receipt` (maintenance `Maintenance Due`, sanitization `Pending Sanitization`). Driver set back to `Available`.
6. Renter `scheduleReturnPickup` (only when Active Rental) → return-request `Return Requested`, history and catalog `Return Requested`, plus logistics-request `{requestType:'Return Pickup', status:'Pending Assignment'}`.
   - `syncExpiredRentalReturns` (runs on page load): any `Active Rental` past its endDate is auto-converted to a return. `syncMissingReturnPickups` repairs missing return logistics rows. **Both write data whenever rental-ui.js loads (side effects on page load).**
7. Hospital `confirmRentalReturnAtHospital` (when `Delivered to Hospital`) → return `Pending Maint & Sanitization`, creates rental-maintenance ticket (`In Progress`, stage 2) and sanitization-request (`Pending`). Catalog → `Post-Return Inspection`; history → `Returned (Maint & Clean)`.
8. `performMaintenanceCertification` → maintenance `Certified`, ticket `Completed`/stage 5 (or stays `In Progress` if condition Bad). `performSanitization` → `Certified Clean`, sanitization requests `Completed`. **Auto-promote**: when both are certified, condition is not Bad and `pendingHospitalRelease`, catalog → `Available`, return → `Returned`, history → `Returned`.
9. `markReturnedUnitAvailable`: manual release by the hospital (same checks).
10. `recallEquipment` (owning hospital, Active Rental only) → recall-request `Pickup Scheduled with Logistics`, return-request + return-pickup logistics request, catalog `Return Requested`, rental-request `Recalled (Return Pickup Scheduled)`.
11. `runAutoScheduler`: creates sanitization-requests / rental-maintenance tickets for catalog units whose `nextSanitizedDate` / `nextMaintenanceDate` is due.
12. Renter extension (in `rental-extension.html`, not in RentalUI): updates endDate/cost directly.

**Settlements**: the `settlements` entity exists in `ENTITY_KEYS` and the seed, but **no code reads or writes it**. `expenses` are written (ACQUISITION, TRANSPORTATION, MAINTENANCE) but **no page displays them**. Both are backend/feature gaps.

### 2.4 `shared/shell.js` (747 lines) → `EquipCare.Shell`
- `Shell.init({requiredRole, navId, pageTitle})`: redirects to signin if not logged in; renders sidebar (collapsible groups, badges computed from DB counts per role via `getSidebarGroups`), header (title, global asset search for IM only, notifications popover filtered by role/hospital/user, profile menu, logout ×3), footer (fake newsletter/social links), drawer and modal containers. Shows an "access restricted" callout when the role does not match. Returns `{user, role, hosp, main}`.
- **Auto pagination**: a MutationObserver paginates any `.data-table` longer than 7 rows.
- **Global form validation**: capture-phase submit listener (required, email, Indian mobile `^[6-9]\d{9}$`, minLength, number min/max, start ≤ end date).
- Edit-profile modal (photo as base64 data URL, max 2 MB), JSON export/import modal (defined but not wired to a button).

### 2.5 `shared/validation.js` (156 lines) → `EquipCare.Validator`
`validateEmail`, `validatePhone` (+ `normalizePhone` for +91/0 prefixes), `validateRequiredText`, `validateDateRange`, `setFieldError`, `attachLiveValidation`, `validateAll`, `paginateList`, `renderPager`. **Only used by `index.html`, `signin.html`, `signup.html`.** Role pages use the duplicate validator in shell.js instead.

### 2.6 `shared/base.css` (735 lines)
Design tokens in `:root` (navy/teal/blue/green/amber/red/slate palette, radius, shadows, `--sidebar-width:264px`, `--header-height:64px`) and ~170 classes: layout (`app-shell, sidebar, main-wrapper, top-header, main-content`), `btn-*`, `card*`, `kpi-*`, `data-table`, `table-wrap`, `pill-*`, `callout-*`, `form-*`, `grid-2/3/4`, `kv-*`, `tabs-bar/tab-btn`, modal/drawer/toast, pagination, timeline stepper, charts, `equipment-card`. 6 `@media` blocks. Per-page CSS files are tiny (1–54 lines). There are **145 inline `style="..."`** attributes in the pages.

---

## 3. Incomplete / duplicated / inconsistent / buggy

### 3.1 Structure & files
1. **Mixed page style**: 30 pages use separate `.html/.css/.js`. **26 pages use inline `<script>`** with no css/js files (all of `external-renter/`, all of `sanitization-team/`, `hospital-manager/{rental-requests,rental-history,returns,reports}`, `logistics-team/{active-deliveries,scheduled-deliveries,track-otp,view-request,reports,support-tickets}`, `maintenance-team/certificates`).
2. **Orphan files** never loaded by any HTML: `external-renter/catalog-preview.js`, `external-renter/dashboard.js`, `external-renter/catalog-preview.css`, `external-renter/dashboard.css`. They are older copies; e.g. `catalog-preview.js` uses `navId:'catalog'`, which does not exist in the sidebar.
3. `data/*.json` (33 files) are **never read**. `shared/seed-data.js` is the real seed. They can drift apart.
4. README says "19 entities", but there are 33. The JSON-tools modal says "All 19 Entities".
5. Duplicate validators (`validation.js` vs `shell.js installGlobalFormValidation`) and duplicate `statusPill`/`nextId` (core vs RentalUI, with different rules).
6. Duplicated UI logic: `hospital-manager/dashboard.js` re-implements the request modal (`requests.js`) and the receipt buttons (`deliveries.js`). `add-equipment.js` re-implements the add category/model modals from `categories-models.js`.

### 3.2 Naming & data-model inconsistencies
7. **Primary key styles**: `hospital_id`, `role_id`, `employee_id` (snake_case) vs `categoryId`, `modelId`, `assetId`, `requestId` (camelCase) vs `id` (all rental entities) vs `sanitizationId`, `recallId`. Foreign keys also differ: `employees.hospital_id` vs `assets.currentHospitalId` vs `requests.hospitalId`; `hospitals.hospital_name` vs `models.equipmentName` vs `catalog.name`.
8. **Status casing**: internal statuses are `UPPER_SNAKE`; rental statuses are free text with spaces and `&` (`'Pending Maint & Sanitization'`, `'Recalled (Return Pickup Scheduled)'`). `sanitizationStatus` on internal assets is Title Case too (`'Certified Clean'`), and the code checks both `'Certified Clean'` and `'CERTIFIED_CLEAN'`.
9. Two equipment masters (`equipment-assets` vs `rental-catalog`) with no link. Internal `RENTAL_POOL` is labelled "Future Rental (Disabled)" while a full rental marketplace runs on separate data. **No UI can create `rental-catalog` items.**
10. `sanitization-records.equipmentId` stores both internal `assetId` and catalog `id`.
11. `renter-profile` is a **single object** (key `null`), not per user. Every signup or renter profile edit overwrites the one shared profile.
12. Hardcoded fallbacks: `'HOSP-001'` (rental-ui.js lines 213, 420, 528, 622; raise-sanitization.html line 82), `'EXT-DEMO-01'`, `'EMP-013'`/`'Meenakshi Joshi'` in `performSanitization`, `transportCost: 160`, vehicle `'MedVan-03 (TS-09-EQ-3310)'`, year `2026` baked into IDs (`EXP-2026-`, `ALLOC-2026-`, `TRF-2026-`, `REQ-2026-`, `MNT-2026-`, `CNT-2026-`).
13. `equipment-requests.requestItems` is an array, but only `[0]` is ever used.

### 3.3 Functional bugs
14. **Cart never cleared after a rental request**: `rental-ui.js` line 240 uses `action: 'remove'`, but `Store.batch` only understands `delete`, so the op is silently ignored.
15. **ID collisions in auto-scheduler**: `nextId('sanitization-requests','SR') + String(createdCount)` gives values like `SR0051` + `0` → `SR00510`. IDs are non-sequential and can collide.
16. Random IDs: `contractId` and `MNT-2026-<random>` cert numbers can collide.
17. **OTP bypass / no real OTP**: `track-otp.html` shows the OTP to the logistics user ("Demo OTP: …", line 80). The renter or recipient never sees it. "Advance Stage" and clicking a timeline step (lines 113, 121) set `status:'Delivered'` with a direct `Store.update`, bypassing `completeDeliveryWithOtp`. The catalog/history are then never updated, the driver stays Busy and the logistics-request stays Assigned.
18. **Rental extension has no approval or availability check** (`rental-extension.html`). The renter changes the contract directly.
19. **Broken notification links**: `linkView` is a relative page name sent to several roles, but not every role has that page. Examples: `['ROLE-LOGISTICS','ROLE-HOSP-MGR']` → `transfers.html` (hospital manager has none); `['ROLE-INV-MGR','ROLE-MAINT']` → `transfers.html`/`readiness.html` (maintenance has none); `['ROLE-HOSP-MGR','ROLE-INV-MGR']` → `deliveries.html` (inventory manager has none); `['ROLE-MAINT','ROLE-SANITIZATION']` → `maintenance-queue.html` (sanitization has none). Result: 404.
20. **Hospital-manager maintenance ticket** (dashboard) only lists `rental-catalog` units. There is no way to report a fault on an internal `equipment-asset`.
21. **Missing RBAC checks**: `RentalUI.performSanitization` and `performMaintenanceCertification` call no `assertRole`. Engine mixes `assertPermission` and `assertRole`.
22. **Side effects on page load**: `rental-ui.js` runs `syncExpiredRentalReturns()` and `syncMissingReturnPickups()` on every page that includes it, and also from page scripts (called twice on some pages). In the backend this should be a scheduled job (`@Scheduled`).
23. `logistics-support` page can only resolve tickets. **Nothing creates tickets**, so the page is always empty.
24. Group Admin: roles page can't edit permissions. Policies page is read-only. Categories/models/reserves have no edit or delete.
25. Security (fine for a demo, must not be ported): plaintext passwords in `CREDENTIALS.txt`; `Auth.login` accepts `emp.password === password`; client-side hashing with a fake fallback hash; all RBAC is client-side; any user can edit `localStorage`.
26. Session is `sessionStorage` (per tab). `Shell.init` uses `../signin.html` relative paths. Logout goes to `../index.html`, but switch-account goes to `../signin.html`.
27. `shell.js` auto-pagination hides rows with `style.display`, which fights with page-level filters and with RentalUI's own pagination (`catalog-preview`, `maintenance-history` use `RentalUI.paginate`).
28. 145 inline styles plus template-string HTML everywhere, which makes it hard to read for beginners. The React port fixes this naturally.

### 3.4 Navigation gaps (by design, but must become routes with params)
- Not in sidebar, reached by link: `logistics-team/view-request.html?id=`, `track-otp.html?id=`, external `equipment-details?id=`, `request-details?id=`, `rental-extension?id=`, `return-request?rhId=`, `raise-maintenance?rhId|reqId=`, `raise-sanitization?rhId=`.
- Query-string filters used: IM `equipment-inventory?search|status|pool|hospital|category|maint|cal|condition`, `readiness?filter=`, `requests?openRequestId|status=`, `transfers?status=`, `categories-models?tab=`, HM `inventory?status=`.

---

## 4. Recommended React migration design (simple, beginner-friendly)

### 4.1 Tooling
- **Vite + React 18** (`npm create vite@latest equipcare-ui -- --template react`), JavaScript (not TypeScript, to keep it simple).
- `react-router-dom` v6, `axios` (one configured instance). **No Redux, no UI library, no Tailwind/Bootstrap.**
- State: `useState`/`useEffect` per page, and **one** `AuthContext` (user, role, hospital, token, login/logout). An optional small `ToastContext`. A small custom hook `useFetch` is fine but not required.

### 4.2 Folder structure
```
equipcare-ui/
  src/
    main.jsx                  // ReactDOM + <BrowserRouter> + <AuthProvider>
    App.jsx                   // all <Routes>
    styles/
      base.css                // copied 1:1 from shared/base.css (global import in main.jsx)
      login.css               // from login.css
      landing.css             // from index.html <style>
    services/
      api.js                  // axios instance: baseURL from import.meta.env.VITE_API_URL, JWT header, 401 → logout
      authService.js          // login, register, me
      hospitalService.js      // getHospitals, createHospital, updateHospital, setStatus
      employeeService.js, roleService.js, settingsService.js, auditService.js
      equipmentService.js     // assets, categories, models, reserves, register batch, reclassify, retire
      requestService.js       // equipment requests, eligible stock, decision
      allocationService.js, transferService.js
      maintenanceService.js   // maintenance/calibration/inspection
      sanitizationService.js
      rentalService.js        // catalog, rental requests, history, returns, recalls, extensions
      logisticsService.js     // logistics requests, deliveries, OTP, drivers, support
      notificationService.js
    context/
      AuthContext.jsx
      ToastContext.jsx
    routes/
      ProtectedRoute.jsx      // checks login + allowedRoles (replaces Shell.init requiredRole)
    constants/
      roles.js                // ROLE_ADMIN = 'ROLE-ADMIN' ... + ROLE_HOME paths
      statuses.js             // status → {label, tone}; single source replacing both statusPill maps
      menus.js                // sidebar groups per role (from shell.js getSidebarGroups)
    utils/
      format.js               // formatINR, formatDate, addDays, today
      validators.js           // from validation.js (email, phone, required, dateRange)
      exportCsv.js
    components/
      layout/  AppLayout.jsx, Sidebar.jsx, Header.jsx, Footer.jsx, NotificationBell.jsx, ProfileMenu.jsx
      common/  DataTable.jsx, Pagination.jsx, Modal.jsx, Drawer.jsx, StatusBadge.jsx, StatCard.jsx,
               Card.jsx, Callout.jsx, FilterBar.jsx, FormField.jsx, Tabs.jsx, EmptyState.jsx,
               ConfirmDialog.jsx, Loader.jsx, ErrorMessage.jsx
      charts/  DonutChart.jsx, BarList.jsx            // port Charts.donut / Charts.bars as SVG/JSX
      domain/  AssetDetailsDrawer.jsx, TransferDetailsDrawer.jsx, CertificateModal.jsx,
               MaintenanceTicketModal.jsx, OtpTimeline.jsx, EquipmentCard.jsx
    pages/
      public/   LandingPage.jsx, SignInPage.jsx, SignUpPage.jsx, NotFoundPage.jsx
      admin/    AdminDashboard.jsx, HospitalsPage.jsx, RolesPage.jsx, EmployeesPage.jsx, PoliciesPage.jsx, AuditLogsPage.jsx
      inventory/ InventoryDashboard.jsx, EquipmentInventoryPage.jsx, AddEquipmentPage.jsx, CategoriesModelsPage.jsx,
                 RequestsPage.jsx, AllocationsPage.jsx, TransfersPage.jsx, ReadinessPage.jsx
      hospital/ HospitalDashboard.jsx, BranchInventoryPage.jsx, ReservesPage.jsx, MyRequestsPage.jsx, DeliveriesPage.jsx,
                RentalRequestsPage.jsx, RentalHistoryPage.jsx, ReturnsPage.jsx, BranchReportsPage.jsx
      maintenance/ MaintenanceDashboard.jsx, MaintenanceQueuePage.jsx, CalibrationPage.jsx, InspectionsPage.jsx, MaintenanceCertificatesPage.jsx
      sanitization/ SanitizationDashboard.jsx, SanitizationQueuePage.jsx, SanitizationCertificatesPage.jsx
      logistics/ LogisticsDashboard.jsx, TransferOrdersPage.jsx, InTransitPage.jsx, ScheduledDeliveriesPage.jsx,
                 ViewLogisticsRequestPage.jsx, ActiveDeliveriesPage.jsx, TrackOtpPage.jsx, LogisticsReportsPage.jsx, SupportTicketsPage.jsx
      renter/   RenterDashboard.jsx, CatalogPage.jsx, EquipmentDetailsPage.jsx, MyRequestsPage.jsx, RequestDetailsPage.jsx,
                RentalHistoryPage.jsx, RentalExtensionPage.jsx, ReturnRequestPage.jsx, RaiseMaintenancePage.jsx,
                RaiseSanitizationPage.jsx, MaintenanceHistoryPage.jsx, ProfileCartPage.jsx
```
Optional: a page can have its own `XxxPage.css` (plain CSS, imported in the component) for the few page-specific styles. Use **page-prefixed class names** (`.add-equipment-serial-grid`) to avoid clashes, since plain CSS is global. CSS Modules are allowed by Vite with zero config, but plain global CSS with prefixes is simpler for beginners.

### 4.3 Routing (react-router v6)
```
/                       LandingPage
/signin, /signup        public
/admin/*                ProtectedRoute allowedRoles=['ROLE-ADMIN']  → AppLayout (Sidebar+Header+<Outlet/>)
   dashboard | hospitals | roles | employees | policies | audit-logs
/inventory/*            ['ROLE-INV-MGR']
   dashboard | equipment | equipment/new | catalog-setup?tab= | requests/:requestId? | allocations | transfers | readiness?filter=
/hospital/*             ['ROLE-HOSP-MGR']
   dashboard | inventory | reserves | requests | deliveries | rental-requests | rental-history | returns | reports
/maintenance/*          ['ROLE-MAINT']        dashboard | queue | calibration | inspections | certificates
/sanitization/*         ['ROLE-SANITIZATION'] dashboard | queue | certificates
/logistics/*            ['ROLE-LOGISTICS']
   dashboard | transfer-orders | in-transit | rental-jobs | rental-jobs/:id | deliveries | deliveries/:id/track | reports | support
/renter/*               ['ROLE-EXTERNAL']
   dashboard | catalog | catalog/:equipmentId | requests | requests/:id | rentals | rentals/:id/extend |
   rentals/:id/return | rentals/:id/maintenance | rentals/:id/sanitization | tickets | profile
*                       NotFoundPage
```
- Use `useParams()` instead of `?id=` and `useSearchParams()` for filters.
- `ROLE_HOME` becomes `/admin/dashboard` etc. Notifications should carry a **route path** (or type + id) from the backend, not a relative file name. That fixes bug #19.
- `Sidebar` reads `menus.js[role]`. Badge counts come from one backend endpoint `GET /api/dashboard/sidebar-counts` (keep it optional at first; static menus are fine in early batches).

### 4.4 Reusing base.css
1. Copy `shared/base.css` → `src/styles/base.css` and `import './styles/base.css'` once in `main.jsx`. All class names stay the same, so JSX is a near-literal port (`class` → `className`).
2. Turn the 145 inline styles into small utility classes in base.css (`.flex-gap-8`, `.mb-4`, `.fw-700`) or page CSS. Avoid `style={{}}` except for dynamic widths (bar charts).
3. Modal, drawer and toast: keep the CSS. In React, show/hide with state (`{isOpen && <Modal>}`) instead of toggling `.hidden`.
4. Delete the MutationObserver pagination; use `<DataTable pageSize={7}>` with built-in pagination.

### 4.5 Reusable components (props kept simple)
| Component | Replaces | Props (suggested) |
|---|---|---|
| `AppLayout` | `Shell.init` markup | renders Sidebar, Header, `<Outlet/>`, Footer |
| `Sidebar` | `getSidebarGroups` + collapsible groups | `menu`, `activePath` (via `NavLink`) |
| `Header` | top header, search, bell, profile | `title` (from route handle or prop) |
| `NotificationBell` | popover + mark all read | fetches `/api/notifications/me` |
| `DataTable` | every `<table class="data-table">` | `columns=[{key,label,render}]`, `rows`, `pageSize=7`, `emptyText` |
| `Pagination` | shell auto-pager, RentalUI.renderPagination | `page`, `totalPages`, `onChange` |
| `Modal` | `openModal/closeModal` | `title`, `isOpen`, `onClose`, `children` |
| `Drawer` | `openDrawer` | `kicker`, `title`, `isOpen`, `onClose` |
| `StatusBadge` | both `statusPill`s | `status` (looks up `constants/statuses.js`) |
| `StatCard` | `.kpi-card` | `label`, `value`, `foot`, `accent`, `to` |
| `Card`, `Callout`, `Tabs`, `FilterBar`, `FormField`, `EmptyState`, `Loader`, `ErrorMessage` | repeated markup | simple |
| `DonutChart`, `BarList` | `Charts.donut/bars` | `segments`, `items` |
| `AssetDetailsDrawer`, `TransferDetailsDrawer`, `CertificateModal`, `MaintenanceTicketModal` | the shared drawers/modals in core.js and rental-ui.js | `id`, `onUpdated` |
| `Toast` via `ToastContext` | `showToast` | `showToast(msg, 'error')` |

**Rule for beginners**: a page component should only fetch data, hold `useState`, and render components. All business rules (eligibility, reserve floor, status recompute, OTP check) move to **Spring Boot services**. React only shows the error message the API returns. This removes ~2,500 lines of `Engine`/`RentalUI` logic from the frontend.

Page template to standardize on:
```jsx
function TransfersPage() {
  const [transfers, setTransfers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => { loadTransfers(); }, []);

  async function loadTransfers() {
    try {
      setLoading(true);
      const data = await transferService.getAll();
      setTransfers(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }
  ...
}
```

### 4.6 Migration order (small batches, each one demo-able)
Before any backend exists, `services/*.js` can return mock data (port `seed-data.js` to `src/mocks/`). Then switch each service to axios as each microservice comes up.

| Batch | Scope | Why this order |
|---|---|---|
| 0 | Vite setup, base.css import, `AppLayout`, `Sidebar`, `Header`, `Modal`, `Drawer`, `DataTable`, `StatusBadge`, `StatCard`, `Toast`, `constants/*`, `AuthContext`, `ProtectedRoute`, `api.js` | foundation |
| 1 | Landing, Sign in, Sign up (+ auth-service JWT) | needed for everything |
| 2 | Group Admin, all 6 pages (simple CRUD) | easiest; proves the CRUD pattern |
| 3 | IM master data: Categories/Models/Reserves, Equipment Inventory + AssetDetailsDrawer, Add Equipment | core master data |
| 4 | Internal sharing flow: HM Requests → IM Requests (review & match) → IM Allocations → Logistics Transfer Orders / In-Transit → HM Deliveries → IM Transfers | the main business workflow end to end |
| 5 | Readiness: Maintenance Queue (internal part), Calibration, Inspections, IM Readiness, HM Inventory (usage), HM Reserves, Sanitization queue (internal part) | safety lifecycle |
| 6 | Dashboards for IM, HM, Maintenance, Logistics, Sanitization (they aggregate data from earlier batches) | needs the earlier data |
| 7 | Rental marketplace, renter side: Catalog, Details, Cart/Profile, My Requests, Request Details | |
| 8 | Rental operations: HM Rental Requests → Logistics Scheduled/View Request/Active/Track OTP → Renter Rental History/Extension/Return → HM Returns/Recall → Maintenance & Sanitization certificates (rental part) | the second big workflow |
| 9 | Reports (HM, Logistics), Support tickets, Audit, Notifications polish, profile photo | nice-to-have |

Fix these during migration (do not port the bugs): #14 cart, #15/#16 IDs (let the DB generate them), #17 OTP (the backend generates it and shows/sends it to the **renter**; logistics only enters it; stage changes go through the API), #18 extension approval, #19 notification links, #21 RBAC (backend `@PreAuthorize`), #22 page-load syncs → `@Scheduled` job, #11 per-user renter profile.

### 4.7 Notes for the backend team (from the frontend view)
- Normalize to one naming style in JSON (camelCase: `hospitalId`, `hospitalName`, `employeeId`) and one status style (Java `enum` UPPER_SNAKE, e.g. `ACTIVE_RENTAL`, `PENDING_MAINT_AND_SANITIZATION`). The frontend maps enum → label in `constants/statuses.js`.
- Decide whether rental units become `equipment-assets` with `poolType = RENTAL_POOL` (recommended: one equipment master) or stay a separate `rental_catalog` table linked by `asset_id`.
- Suggested service split, matching the pages: `auth-service` (users, roles, JWT), `org-service` (hospitals, employees, settings, audit), `inventory-service` (categories, models, assets, reserves, requests, allocations), `logistics-service` (transfers, rental deliveries, OTP, drivers, support), `maintenance-service` (maintenance, calibration, inspection, sanitization), `rental-service` (catalog, rental requests, contracts, returns, recalls, extensions, cart), `notification-service`. Plus an API gateway so React calls one base URL.

---

## 5. Size / complexity estimate per role

Lines = current HTML+JS for that role, excluding shared files.

| Role | Pages | Current LOC | Complexity | Notes | Rough React effort* |
|---|---|---|---|---|---|
| Public/Auth | 3 | ~860 (index 549) | Low | Landing is mostly static markup | 1.5 days |
| Group Admin | 6 | ~430 | **Low** | Pure CRUD tables + 3 forms | 2 days |
| Inventory Manager | 8 | ~1,190 | **High** | Bulk registration with serials, review & match with reserve headroom, asset drawer, many filters | 6–7 days |
| Hospital Manager | 9 | ~1,120 | **Medium-High** | Internal + rental duties, usage toggles, recall, returns | 5–6 days |
| Maintenance Team | 5 | ~720 | Medium | Queue merges internal + rental, 3 outcome types | 3–4 days |
| Sanitization Team | 3 | ~360 | Low-Medium | One queue with 3 sections | 1.5–2 days |
| Logistics Team | 9 | ~820 | Medium-High | Two delivery systems, OTP timeline | 4–5 days |
| External Renter | 12 | ~1,500 | Medium | Many small form pages, cart, extension, return | 5–6 days |
| Shared components (layout, table, modal, drawer, charts, contexts, services) | n/a | replaces ~4,700 lines of shared JS/CSS | Medium | Build once in batch 0 | 4–5 days |

*Effort is for one beginner-to-intermediate developer doing the frontend only, against mocked or ready APIs. Total ≈ 33–40 developer-days. The business logic in `core.js` Engine (~720 lines) and `rental-ui.js` (~1,300 lines of workflow) moves to Spring Boot and is **the largest backend effort**, not frontend.

Overall: about **55 pages / screens**, of which ~10 are route-param sub-pages. Around **15 reusable components** cover ~80% of the UI.
