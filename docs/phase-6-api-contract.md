# Phase 6 — API Contract (Rental operations: delivery with OTP, extensions, returns, recalls)

> New **logistics-service** (`/api/logistics/**`, port 8085, schema `logistics`) plus additions to
> **rental-service**, **inventory-service** and **maintenance-service**. General rules: `phase-1-api-contract.md` §0.
> Earlier contracts: phase 4 (tickets, sanitization) and phase 5 (catalog, requests, rentals).
> Port the rules from `EquipCare_Updated/shared/rental-ui.js` (assignLogisticsDispatch ~714, completeDeliveryWithOtp ~774,
> scheduleReturnPickup ~408, confirm return ~896, markReturnedUnitAvailable ~1009, recall ~1150) and the pages listed in §7.
> Do NOT port the bugs in `docs/01-frontend-analysis.md` §3: #17 (OTP shown to logistics, stages bypass OTP),
> #18 (extension with no approval), #22 (browser page-load syncs).

## 0. Big design decisions

1. **Real OTP, held by the receiver.** When logistics assigns a driver, the server makes a random 6-digit OTP
   (`SecureRandom`), stores **only a BCrypt hash**, and sends the plain OTP to the **receiver** in a notification:
   - rental delivery → the renter (`targetUserId`),
   - return pickup → the Hospital Manager of the owning hospital (`targetHospitalId` + role HM).
   Logistics never sees it. The driver asks the receiver for it and types it in. The receiver can ask for a new OTP
   (`resend-otp`), which replaces the hash. After `app.otp.max-attempts` (config, 5) wrong tries the delivery is locked
   until a new OTP is sent.
2. **DELIVERED can only be reached through OTP.** The stage endpoint accepts only PACKED → SHIPPED → IN_TRANSIT →
   REACHED_DESTINATION, one step forward at a time.
3. **Extensions need hospital approval** (prototype changed the contract directly). The renter asks; the owning HM approves or rejects.
4. **Services stay in step through small "callback" calls** with the forwarded JWT (no message broker):
   rental-service → logistics (create job); logistics → rental (dispatched / delivered / arrived);
   rental → inventory (asset rental status); rental → maintenance (post-return ticket + sanitization request);
   inventory → rental (rental-pool asset ready again). Each callee allows the caller's role for that endpoint only.
   If a call that changes state fails, the caller's transaction is rolled back and 503 is returned — except the
   "asset ready again" hook, which is fire-and-forget with a manual fallback button (§4.6).
5. Auto-return at the end date is a scheduled job in **Phase 7**. Support tickets and logistics reports are Phase 7 too.

## 1. Enums

logistics-service:
- `JobType`: `RENTAL_DELIVERY`, `RETURN_PICKUP`.
- `JobPriority`: `URGENT`, `HIGH`, `NORMAL`.
- `JobStatus`: `PENDING_ASSIGNMENT`, `ASSIGNED`, `COMPLETED`, `CANCELLED`.
- `DeliveryStage`: `PACKED`, `SHIPPED`, `IN_TRANSIT`, `REACHED_DESTINATION`, `DELIVERED` (stage number = position + 1, not stored).
- `PersonnelStatus`: `AVAILABLE`, `BUSY`, `OFF_DUTY`.

rental-service (extend the Phase 5 enums):
- `RentalStatus`: `AWAITING_DISPATCH`, `DISPATCHED`, `ACTIVE`, `RETURN_REQUESTED`, `RETURN_IN_TRANSIT`, `RETURNED_TO_HOSPITAL`, `RETURNED_PENDING_CHECKS`, `RETURNED`.
- `RentalRequestStatus`: add `RECALLED`.
- `ExtensionStatus`: `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`.
- `ReturnType`: `CUSTOMER_REQUEST`, `HOSPITAL_RECALL`, `AUTO_DUE_DATE` (the last is used in Phase 7).
- `ReturnStatus`: `RETURN_REQUESTED`, `PICKUP_IN_TRANSIT`, `DELIVERED_TO_HOSPITAL`, `PENDING_CHECKS`, `RETURNED`.
- `RecallUrgency`: `CRITICAL`, `HIGH`, `MEDIUM`, `LOW`.

inventory-service: `CustodyStatus` gets `WITH_RENTER` (if missing); history events `RENTAL_DISPATCHED`, `RENTAL_DELIVERED`, `RENTAL_RETURNED`.
maintenance-service: ticket source `POST_RETURN` and request source `POST_RETURN` already exist; tickets/requests get an optional `rental_id`.

## 2. logistics-service tables (schema `logistics`)

- `delivery_personnel`: personnel_id PK (`DP-001`), full_name, phone, vehicle_number, vehicle_type, status, current_job_id NULL, created_at, updated_at. Seed: the 4 drivers from `EquipCare_Updated/data/delivery-personnel.json`.
- `logistics_job`: job_id PK (`LJ-000001`), job_type, priority, status, rental_id, rental_request_id NULL, return_id NULL, catalog_item_id, asset_id, equipment_name (snapshot), hospital_id, renter_id, receiver_user_id NULL (renter for delivery), pickup_address, drop_address, expected_date, notes, created_at, updated_at.
- `delivery`: delivery_id PK (`DLV-000001`), job_id UNIQUE, personnel_id, vehicle_number, stage, expected_arrival_at TIMESTAMP, otp_hash, otp_sent_at, otp_failed_attempts INT, otp_verified_at NULL, notes, dispatched_at, delivered_at, created_at, updated_at.

## 3. logistics-service endpoints (`/api/logistics`)

| Method | Path | Who | Body → Response |
|---|---|---|---|
| POST | `/jobs` | HM, EXT (called by rental-service) | `{ jobType, priority, rentalId, rentalRequestId, returnId, catalogItemId, assetId, equipmentName, hospitalId, renterId, receiverUserId, pickupAddress, dropAddress, expectedDate, notes }` → `JobResponse` 201 |
| GET | `/jobs?status=&type=` | LOG, ADMIN | → `JobResponse[]` (newest first; includes `delivery` summary when assigned) |
| GET | `/jobs/{jobId}` | LOG, ADMIN | → `JobResponse` |
| POST | `/jobs/{jobId}/assign` | LOG | `{ personnelId, vehicleNumber (optional → driver's vehicle), expectedArrivalAt, notes }` → `DeliveryResponse`. Job must be PENDING_ASSIGNMENT, driver AVAILABLE (400 otherwise). Creates delivery at stage `PACKED`, driver BUSY, job ASSIGNED, OTP made and sent (§0.1), then calls rental `dispatched` callback. |
| GET | `/deliveries?status=active\|completed` | LOG, ADMIN | → `DeliveryResponse[]` |
| GET | `/deliveries/{deliveryId}` | LOG, ADMIN; the receiver (EXT renter of that job / HM of that hospital for returns) | → `DeliveryResponse` |
| GET | `/deliveries/by-rental/{rentalId}` | EXT (own), HM (own hospital), LOG, ADMIN | → `DeliveryResponse[]` (both legs) |
| POST | `/deliveries/{deliveryId}/stage` | LOG | `{ stage }` → `DeliveryResponse`. Only the next stage, never DELIVERED (400). |
| POST | `/deliveries/{deliveryId}/notes` | LOG | `{ notes }` → `DeliveryResponse` |
| POST | `/deliveries/{deliveryId}/verify-otp` | LOG | `{ otp }` → `DeliveryResponse`. Stage must be REACHED_DESTINATION (400 "Mark the delivery as Reached Destination first"). Wrong OTP → 400 "Incorrect OTP (N attempts left)". Locked → 400. Correct → stage DELIVERED, job COMPLETED, driver AVAILABLE, rental callback `delivered` (delivery) or `arrived` (return). |
| POST | `/deliveries/{deliveryId}/resend-otp` | the receiver only | `{}` → `{ sentAt }` (new OTP in a new notification; resets attempts) |
| GET | `/personnel` | LOG, ADMIN | → `PersonnelResponse[]` |
| POST | `/personnel` · PUT `/personnel/{id}` | LOG, ADMIN | `{ fullName, phone, vehicleNumber, vehicleType, status }` |
| GET | `/dashboard/rental-summary` | LOG, ADMIN | → `{ pendingJobs, assignedJobs, activeDeliveries, awaitingOtp, completedToday, availableDrivers }` |

`DeliveryResponse`: all columns in camelCase **except `otpHash`**, plus `stageNumber`, `driverName`, `driverPhone`, `jobType`, `equipmentName`, `pickupAddress`, `dropAddress`, `otpLocked` (bool), `timeline: [{ stage, label, done }]`. The OTP itself is never in any response.

## 4. rental-service additions (`/api/rental`)

### 4.1 Approval now creates the delivery job
On approve (Phase 5 flow) rental-service also calls logistics `POST /jobs` (RENTAL_DELIVERY, priority from config `app.rental.delivery-priority` = HIGH, pickup = owning hospital address from org-service, drop = request.deliveryAddress, receiverUserId = renter). Failure → roll back approval, 503.

### 4.2 Callbacks from logistics (role LOG)
| POST | `/internal/rentals/{rentalId}/dispatched` | rental AWAITING_DISPATCH → `DISPATCHED`; inventory `MARK_DISPATCHED` (asset IN_TRANSIT, custody LOGISTICS). For a return leg (`returnId` in body) → return `PICKUP_IN_TRANSIT`, rental `RETURN_IN_TRANSIT`, inventory `MARK_RETURN_DISPATCHED`. Body `{ returnId (optional) }` |
|---|---|---|
| POST | `/internal/rentals/{rentalId}/delivered` | rental → `ACTIVE`, catalog `RENTED`, inventory `MARK_RENTED` (asset RENTED, custody WITH_RENTER). Notify renter + owning HM. |
| POST | `/internal/returns/{returnId}/arrived` | return → `DELIVERED_TO_HOSPITAL`, rental → `RETURNED_TO_HOSPITAL` (the asset stays IN_TRANSIT until the HM confirms receipt). Notify owning HM ("confirm the return"). |

### 4.3 Extensions
| GET | `/rentals/{rentalId}/extensions` | EXT own, HM own hospital, INV, ADMIN | → `ExtensionResponse[]` |
|---|---|---|---|
| POST | `/rentals/{rentalId}/extensions` | EXT (own, rental ACTIVE, no other PENDING extension) | `{ newEndDate, reason }` → 201. newEndDate > current endDate; total days ≤ `app.rental.max-days`. `addedDays`, `addedCost` (days × request daily rate snapshot) computed. Notify HM. |
| POST | `/extensions/{extensionId}/decision` | HM of owning hospital | `{ approve, notes }` (notes required on reject). Approve → rental endDate and totalCost updated. Notify renter. |
| POST | `/extensions/{extensionId}/cancel` | EXT own, PENDING only | → `ExtensionResponse` |

Table `rental_extension`: extension_id PK (`EXT-000001`), rental_id, requested_end_date, previous_end_date, added_days, added_cost, reason, status, decision_notes, decided_by, decided_at, requested_by, created_at.

### 4.4 Returns and recalls
| POST | `/rentals/{rentalId}/return` | EXT own, rental ACTIVE | `{ preferredDate, pickupAddress, reason }` → `ReturnResponse` 201. Return `RETURN_REQUESTED` (type CUSTOMER_REQUEST), rental `RETURN_REQUESTED`, catalog `RETURN_IN_PROGRESS`, logistics job RETURN_PICKUP (priority NORMAL, pickup = given address, drop = owning hospital address, receiver = HM). Pending extension is cancelled. |
|---|---|---|---|
| POST | `/rentals/{rentalId}/recall` | HM of owning hospital, rental ACTIVE | `{ reason, urgency, notes }` → `RecallResponse` 201. Creates recall + return (type HOSPITAL_RECALL, pickup = rental delivery address) + job (URGENT for CRITICAL/HIGH, else HIGH). Request status `RECALLED`. Notify renter. |
| GET | `/returns?status=` | EXT own, HM own hospital, INV, ADMIN | → `ReturnResponse[]` |
| GET | `/recalls` | HM own hospital, INV, ADMIN | → `RecallResponse[]` |
| POST | `/returns/{returnId}/confirm-receipt` | HM of owning hospital, return DELIVERED_TO_HOSPITAL | `{ condition (EXCELLENT/GOOD/NEEDS_REPAIR/DAMAGED), notes }` → `ReturnResponse`. Return `PENDING_CHECKS`, rental `RETURNED_PENDING_CHECKS`; inventory `MARK_RETURNED` (custody HOSPITAL_CUSTODY at owning hospital, sanitization PENDING_SANITIZATION, maintenance REQUIRED, condition as given → recompute); maintenance-service: post-return ticket (source POST_RETURN, rentalId) + sanitization request (source POST_RETURN). Notify MAINT and SAN roles. |
| POST | `/returns/{returnId}/complete` | HM of owning hospital (manual fallback) | `{}` → `ReturnResponse`. Allowed only when the asset is ready again (bookable readiness rules from Phase 5, ignoring catalog status). Return `RETURNED`, rental `RETURNED`, catalog `AVAILABLE`. 400 with the readiness reasons otherwise. |
| POST | `/internal/assets/{assetId}/ready` | MAINT, SAN, INV (called by inventory) | `{}` → 204. If the asset belongs to a return in PENDING_CHECKS, do the same as `complete`. Otherwise do nothing. |

Tables: `return_request`: return_id PK (`RET-000001`), rental_id, return_type, status, preferred_date, pickup_address, reason, receipt_condition, receipt_notes, received_by, received_at, completed_at, created_by, created_at, updated_at. `recall`: recall_id PK (`REC-000001`), rental_id, return_id, reason, urgency, notes, recalled_by, recalled_at.

`RentalResponse` gains: `extensions` (count + latest), `activeReturn` (summary or null), `canExtend`, `canReturn`, `canRecall` (booleans computed on the server for the caller).

### 4.5 Dashboards
Renter summary: `activeRentals` now counts DISPATCHED + ACTIVE; add `returnsInProgress`, `pendingExtensions`.
Hospital summary: add `activeRentals`, `pendingExtensions`, `returnsToConfirm`, `returnsInChecks`.

### 4.6 The "asset ready again" hook
inventory-service: after `AssetReadinessService.recomputeOperationalStatus` turns a **RENTAL_POOL** asset AVAILABLE through a readiness update, call rental `POST /internal/assets/{assetId}/ready` (fire-and-forget, log a warning on failure). The HM `complete` button is the fallback.

## 5. inventory-service additions

`POST /assets/{assetId}/rental-status` gains actions (caller roles: HM, EXT, LOG via rental-service):
- `MARK_DISPATCHED`: from RESERVED → IN_TRANSIT, custody LOGISTICS (or the existing in-transit custody value).
- `MARK_RENTED`: from IN_TRANSIT → RENTED, custody WITH_RENTER.
- `MARK_RETURN_DISPATCHED`: from RENTED → IN_TRANSIT.
- `MARK_RETURNED`: from IN_TRANSIT → custody HOSPITAL_CUSTODY at the owning hospital; body may carry `condition`; sets sanitization PENDING_SANITIZATION and maintenance REQUIRED; then recompute.
Body: `{ action, referenceId, condition (optional) }`. Wrong starting status → 400 "Asset X cannot go from S by A".

## 6. maintenance-service additions

- `POST /tickets` and `POST /sanitization/requests` also accept **EXT** for an asset of the renter's own ACTIVE rental (check with rental-service `GET /api/rental/rentals?status=ACTIVE` using the forwarded JWT). Body gains optional `rentalId`. Ticket `raisedByRole = ROLE-EXTERNAL`, source `RENTER`.
- `POST /internal/post-return` (HM, called by rental-service): `{ assetId, hospitalId, rentalId, condition, notes }` → creates the POST_RETURN ticket and sanitization request in one transaction; returns both ids.
- `GET /tickets` and `GET /sanitization/requests` for EXT return only rows the renter raised.

## 7. Gateway

Route `/api/logistics/**` → `${LOGISTICS_SERVICE_URL:http://localhost:8085}`.

## 8. Frontend pages in Phase 6

| Route | Page (port of) | Notes |
|---|---|---|
| `/logistics/rental-jobs` | `logistics-team/scheduled-deliveries` + `view-request` | queue of RENTAL_DELIVERY and RETURN_PICKUP jobs (filters type/status/priority); "Assign" modal: driver picker (available drivers), vehicle, expected arrival, notes |
| `/logistics/deliveries` | `active-deliveries` + `track-otp` | active deliveries list; tracking drawer with the 5-step timeline, "Advance to next stage" button, notes, and "Verify OTP" box (enabled only at REACHED_DESTINATION). Shows the message "Ask the receiver for the OTP" — never shows an OTP |
| `/logistics/dashboard` | update | replace the Phase 6 placeholder cards with rental-summary KPIs + driver availability |
| `/renter/rentals` | `external-renter/rental-history` | my rentals with status, dates, cost; actions by the `can*` flags: Extend, Return, Raise Maintenance, Request Sanitization; open details |
| `/renter/rentals/:rentalId` | (details) + `rental-extension` + `return-request` + `raise-maintenance` + `raise-sanitization` | details + timeline (Approved → Dispatched → Active → Return requested → Returned) + delivery tracking (stage, driver, ETA) + "Resend OTP" when the renter is the receiver + extensions list + modals for extend / return / ticket / sanitization |
| `/renter/tickets` | `maintenance-history` | my maintenance tickets + sanitization requests; feedback (rating 1–5 + text) on completed tickets |
| `/hospital/rental-history` | `hospital-manager/rental-history` | rentals of own hospital; pending extensions (approve/reject); Recall modal (reason, urgency, notes) for ACTIVE rentals; details drawer with delivery legs |
| `/hospital/returns` | `hospital-manager/returns` | returns: to confirm (receipt modal with condition + notes, "Resend OTP" for incoming pickups), in checks (shows ticket / sanitization state from the asset readiness), "Complete return" fallback, history; recalls list |

Detail routes go in `DETAIL_PAGES` with a `parentPath` (see `constants/menus.js`). New services: `logisticsJobService.js`, `deliveryService.js`, `personnelService.js`, `extensionService.js`, `returnService.js`; extend `rentalService.js`, `maintenanceService.js`, `sanitizationService.js`.
