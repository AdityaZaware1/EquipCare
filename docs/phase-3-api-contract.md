# Phase 3 — API Contract (Internal sharing workflow)

> Request → review & match → allocation → transfer (logistics) → receipt.
> Still inside **inventory-service** (`/api/inventory/**`, port 8083) because allocation, transfer and asset status
> must change in ONE database transaction. General rules: `phase-1-api-contract.md` section 0. Asset/reserve rules: `phase-2-api-contract.md`.
> Port the rules from `EquipCare_Updated/shared/core.js`: `getAssetEligibility` ~562, `evaluateHospitalReserve` ~602,
> `searchEligibleStockForRequest` ~635, `processRequestDecision` ~856, `cancelAllocation` ~954,
> `updateTransferLogistics` ~980, `confirmHospitalReceipt` ~1036, `submitEquipmentRequest` ~1068.

## 1. Enums

- `RequestStatus`: `PENDING`, `AWAITING_AVAILABILITY`, `PARTIALLY_APPROVED`, `APPROVED`, `REJECTED`, `CANCELLED`
- `RequestPriority`: `URGENT`, `HIGH`, `NORMAL`
- `AllocationStatus`: `PENDING_DISPATCH`, `IN_TRANSIT`, `DELIVERED_PENDING_RECEIPT`, `COMPLETED`, `CANCELLED`, `EXCEPTION`
- `TransferStatus`: `PENDING_LOGISTICS`, `PICKUP_SCHEDULED`, `IN_TRANSIT`, `DELIVERED`, `RECEIVED`, `CANCELLED`, `EXCEPTION` (the prototype's unused `ASSIGNED` is dropped)
- `TransferExceptionType`: `LOST`, `DAMAGED`, `DELAYED`, `OTHER`
- `ReceivingCondition`: `GOOD`, `DAMAGED`
- `RequestDecision`: `ALLOCATE`, `REJECT`, `AWAIT_AVAILABILITY`
- `AssetEventType` adds: `ASSET_RESERVED`, `ALLOCATION_CANCELLED`, `TRANSFER_DISPATCHED`, `TRANSFER_DELIVERED`, `TRANSFER_RECEIVED`, `TRANSFER_REJECTED`, `TRANSFER_EXCEPTION`
- `ExpenseType` adds `TRANSPORTATION`; `CostCenter` adds `LOGISTICS_SHARED`

## 2. Tables (schema `inventory`, new Flyway file `V2__create_sharing_tables.sql`; never edit V1)

- `equipment_request`: request_id PK (`REQ-000001`), hospital_id, requested_by, model_id FK, category_id FK, quantity, fulfilled_quantity (default 0), priority, purpose, required_by DATE (default today + `app.request.default-required-days: 3`), special_specifications, notes, status, decision_notes, decided_by, decided_at, created_at, updated_at. **One item per request** (the prototype's `requestItems[]` is flattened).
- `allocation`: allocation_id PK (`ALLOC-000001`), request_id FK, source_hospital_id NULL (null = central warehouse), destination_hospital_id, model_id, allocated_by, allocation_date, expected_delivery_date, status, notes, created_at, updated_at.
- `allocation_item`: allocation_id FK + asset_id FK (PK both).
- `transfer`: transfer_id PK (`TRF-000001`), allocation_id FK UNIQUE (1 transfer per allocation), source_hospital_id, destination_hospital_id, logistics_user_id, vehicle_details, pickup_date, dispatched_at, expected_delivery_date, delivered_at, delivery_condition, transport_cost NUMERIC(12,2), received_at, received_by, receiving_condition, receipt_notes, exception_type, exception_reason, status, created_at, updated_at. Its assets = the allocation's items.
- `equipment_asset.current_allocation_id` gets a FK to allocation.

Seed: copy any rows in `EquipCare_Updated/data/{equipment-requests,allocations,transfers}.json` (they may be empty); add 2 demo PENDING requests (one URGENT) from HOSP-002 / HOSP-003 so the screens are not empty.

## 3. Eligibility (one method, reused everywhere)

`EligibilityService.check(asset)` → `{ eligible: boolean, reasons: [ "Calibration expired", ... ] }`. Eligible only when ALL pass:
hospital (if any) ACTIVE · pool not FIXED_RESERVE and not RENTAL_POOL · status AVAILABLE · maintenance CLEARED or NOT_REQUIRED (if required) · calibration VALID or DUE_SOON and next date not in the past (if required) · inspection PASSED (if required) · condition EXCELLENT or GOOD · sanitization CERTIFIED_CLEAN.
`AssetResponse` (phase 2) gains `eligibility: { eligible, reasons[] }`.

## 4. Endpoints (all under `/api/inventory`)

### Equipment requests
| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/requests?status=&hospitalId=&priority=` | INV, ADMIN; HM (own hospital forced) | → `RequestResponse[]` newest first |
| GET | `/requests/{requestId}` | INV, ADMIN; HM (own) | → `RequestResponse` |
| POST | `/requests` | HM | `CreateRequestRequest` → 201 `RequestResponse` |
| POST | `/requests/{requestId}/cancel` | HM (own, only PENDING/AWAITING_AVAILABILITY) | `{ reason }` → `RequestResponse` |
| GET | `/requests/{requestId}/eligible-stock` | INV | → `EligibleStockResponse` |
| POST | `/requests/{requestId}/decision` | INV | `DecisionRequest` → `RequestResponse` |

`CreateRequestRequest`: `{ modelId, quantity (1..app.request.max-quantity 20), priority, purpose (required), requiredBy (optional, not in the past), specialSpecifications, notes }` — the hospital comes from the JWT; it must be ACTIVE.
`RequestResponse`: `{ requestId, hospitalId, requestedBy, modelId, equipmentName, categoryId, categoryName, quantity, fulfilledQuantity, remainingQuantity, priority, purpose, requiredBy, specialSpecifications, notes, status, decisionNotes, decidedBy, decidedAt, createdAt, allocations: [ AllocationResponse ] }`.

`EligibleStockResponse`:
```json
{ "requestId": "REQ-000001", "remainingQuantity": 2, "totalEligible": 3,
  "sources": [
    { "sourceHospitalId": null, "distanceKm": 0, "safeMaxPick": 2, "reserveNote": null,
      "assets": [ AssetResponse, ... ] },
    { "sourceHospitalId": "HOSP-001", "distanceKm": 12, "safeMaxPick": 1,
      "reserveNote": "Reserve floor: keep 2 of 3", "assets": [ ... ] } ] }
```
Sources: eligible assets matching the request's **model**, not already at the requesting hospital. Order: central warehouse first, then hospitals by `distanceFromCentralKm` (from org-service). `safeMaxPick` = how many can be taken without breaking that hospital's reserve (central = all).

`DecisionRequest`: `{ decision, assetIds: [...] (ALLOCATE only), expectedDeliveryDate (optional), notes }`.
- `REJECT` / `AWAIT_AVAILABILITY`: only from PENDING / AWAITING_AVAILABILITY / PARTIALLY_APPROVED; sets status + decision notes; notification to HM of that hospital (`linkPath` `/hospital/requests`).
- `ALLOCATE`: 1 ≤ count ≤ remaining; every asset eligible (re-checked!) and not at the destination; per source the reserve must still hold after removal → 400 with a clear message. Group by source: per source one Allocation `PENDING_DISPATCH` + one Transfer `PENDING_LOGISTICS` (expected date = given, else requiredBy, else today + `app.transfer.default-eta-days: 2`). Assets → `RESERVED`, `current_allocation_id` set, history `ASSET_RESERVED`. fulfilled += count → `APPROVED` (fully) or `PARTIALLY_APPROVED`. Notifications: LOG role (`/logistics/transfer-orders`) and the HM (`/hospital/deliveries`). Audit `ALLOCATION_APPROVED`. All in one transaction.

### Allocations
| GET | `/allocations?status=` | INV, ADMIN | → `AllocationResponse[]` |
|---|---|---|---|
| POST | `/allocations/{allocationId}/cancel` | INV | `{ reason }` → `AllocationResponse` |

`AllocationResponse`: `{ allocationId, requestId, sourceHospitalId, destinationHospitalId, modelId, equipmentName, assetIds: [...], allocatedBy, allocationDate, expectedDeliveryDate, status, notes, transferId, transferStatus }`.
Cancel: not allowed when COMPLETED / CANCELLED / EXCEPTION. Before dispatch (transfer PENDING_LOGISTICS / PICKUP_SCHEDULED): assets back to AVAILABLE (allocation id cleared), allocation + transfer CANCELLED, request fulfilled -= count (status → PARTIALLY_APPROVED if > 0 else PENDING). After dispatch: 400 `"Cannot cancel after dispatch; record a transfer exception instead"` (simpler and safer than the prototype).

### Transfers
| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/transfers?status=&destinationHospitalId=` | INV, LOG, ADMIN; HM (destination = own hospital forced) | → `TransferResponse[]` |
| GET | `/transfers/{transferId}` | INV, LOG, ADMIN; HM (if destination is own) | → `TransferResponse` |
| POST | `/transfers/{transferId}/schedule-pickup` | LOG | `{ vehicleDetails, pickupDate }` → `TransferResponse` |
| POST | `/transfers/{transferId}/dispatch` | LOG | `{ vehicleDetails (optional) }` |
| POST | `/transfers/{transferId}/deliver` | LOG | `{ deliveryCondition: GOOD/DAMAGED, transportCost (≥ 0, optional) }` |
| POST | `/transfers/{transferId}/exception` | LOG | `{ exceptionType, reason }` |
| POST | `/transfers/{transferId}/receipt` | HM (destination) | `{ accept: true/false, receivingCondition, notes }` |

`TransferResponse`: `{ transferId, allocationId, requestId, sourceHospitalId, destinationHospitalId, equipmentName, assets: [ { assetId, serialNumber, equipmentName } ], logisticsUserId, vehicleDetails, pickupDate, dispatchedAt, expectedDeliveryDate, deliveredAt, deliveryCondition, transportCost, receivedAt, receivedBy, receivingCondition, receiptNotes, exceptionType, exceptionReason, status, timeline: [ { step: "PENDING_LOGISTICS", label: "Awaiting Logistics", done: true, at: "..." }, ... ] }`.
Rules:
- schedule-pickup: only from PENDING_LOGISTICS; logistics user = caller (JWT); vehicle default from `app.transfer.default-vehicle` → PICKUP_SCHEDULED.
- dispatch: from PENDING_LOGISTICS or PICKUP_SCHEDULED; **re-check readiness** of each asset (eligibility except the AVAILABLE/RESERVED status check) → 400 listing the failing asset; transfer + allocation IN_TRANSIT; assets IN_TRANSIT, custody IN_TRANSIT_LOGISTICS; history.
- deliver: only from IN_TRANSIT → transfer DELIVERED, allocation DELIVERED_PENDING_RECEIPT; transportCost > 0 → expense TRANSPORTATION / LOGISTICS_SHARED; notifications to destination HM (`/hospital/deliveries`) + INV.
- exception: from PICKUP_SCHEDULED / IN_TRANSIT / DELIVERED; transfer + allocation EXCEPTION. LOST → assets LOST + custody UNDER_INVESTIGATION + request fulfilled reverted. Other types → assets back to AVAILABLE at source if not yet dispatched, else QUARANTINED at central (custody CENTRAL_WAREHOUSE). Notify INV.
- receipt: only destination HM, only when DELIVERED. Accept → transfer RECEIVED, allocation COMPLETED, assets: current_hospital_id = destination, location = `"{hospitalCode} Receiving Pool"`, custody HOSPITAL_CUSTODY, status AVAILABLE, allocation id cleared, history `TRANSFER_RECEIVED`. Reject → transfer + allocation EXCEPTION (exceptionType DAMAGED), request fulfilled reverted, assets QUARANTINED + inspection FAILED + condition DAMAGED + maintenance_status REQUIRED (the maintenance team picks them up in Phase 4), URGENT notification to INV + MAINT.
- Every action: audit `TRANSFER_<ACTION>` and history rows.

### Dashboard additions
`/dashboard/summary` (phase 2) adds: `openRequestCount`, `urgentRequestCount`, `activeTransferCount`, `awaitingReceiptCount` (for HM: their own hospital), and alerts for urgent/high open requests and transfers awaiting receipt.
New: `GET /dashboard/logistics-summary` (LOG, INV) → `{ pendingLogistics, pickupScheduled, inTransit, deliveredAwaitingReceipt, exceptions, recentTransfers: [TransferResponse (max 5)] }`.

## 5. Frontend pages in Phase 3

| Route | Page (port of) | Notes |
|---|---|---|
| `/hospital/requests` | `hospital-manager/requests` | list + "New Request" modal (model, qty, priority, purpose, required-by, specs, notes) + cancel |
| `/hospital/deliveries` | `hospital-manager/deliveries` | incoming transfers; Confirm Receipt / Reject with condition + notes |
| `/hospital/dashboard` | update the Phase 2 placeholders | real request + awaiting-receipt widgets |
| `/inventory/requests` | `inventory-manager/requests` | KPIs, filters, "Review & Match" modal: eligible stock grouped by source with safeMaxPick, checkboxes, expected date, notes → Allocate; Reject; Mark Awaiting Availability. Deep link `?requestId=` opens the modal |
| `/inventory/allocations` | `inventory-manager/allocations` | list + details + cancel |
| `/inventory/transfers` | `inventory-manager/transfers` | status KPIs + list + `TransferDetailsDrawer` (timeline) |
| `/inventory/dashboard` | update | request/transfer KPIs and alerts |
| `/logistics/dashboard` | `logistics-team/dashboard` (internal part) | logistics summary; rental widgets are Phase 6 placeholders |
| `/logistics/transfer-orders` | `logistics-team/transfer-orders` | PENDING_LOGISTICS / PICKUP_SCHEDULED orders: Schedule Pickup, Dispatch |
| `/logistics/in-transit` | `logistics-team/in-transit` | IN_TRANSIT / DELIVERED: Mark Delivered (condition, transport cost), Report Exception |

Shared: `TransferDetailsDrawer` + `TimelineStepper` (base.css `.timeline-stepper`). New services: `requestService.js`, `allocationService.js`, `transferService.js`, `logisticsDashboardService.js`.
