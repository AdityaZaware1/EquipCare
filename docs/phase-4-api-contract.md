# Phase 4 — API Contract (Maintenance & Sanitization)

> New **maintenance-service** (`/api/maintenance/**`, port 8084, schema `maintenance`) plus a small readiness API in
> **inventory-service**. General rules: `phase-1-api-contract.md` section 0. Asset enums: `phase-2-api-contract.md`.
> Port the rules from `EquipCare_Updated/shared/core.js` (`recordMaintenanceOutcome` ~1091, `recordSanitizationOutcome` ~1146)
> and the maintenance/sanitization parts of `shared/rental-ui.js` (`performMaintenanceCertification`, `performSanitization`).

## 0. Big design decision (simplifies the prototype)

Because every rental catalog item is linked to a real equipment asset (owner decision), **all maintenance and
sanitization work is done on assets** (`assetId`). There is no separate "rental unit" maintenance or sanitization
system: the prototype's `rental-maintenance` tickets and `sanitization-requests` become ONE ticket table and ONE
request table in maintenance-service, both keyed by `assetId`, with a `source` column.

**Who owns what**
- inventory-service owns the asset's readiness fields and the ONE status rule `recomputeOperationalStatus` (§1).
- maintenance-service owns the work records (maintenance, calibration, inspection, sanitization certificates, tickets, sanitization requests). After saving a record it calls inventory-service (§1) to update the asset. Both happen in the same HTTP request; if the inventory call fails the maintenance transaction is rolled back and a 503 is returned (do NOT save a record the asset does not reflect).

## 1. inventory-service additions (`/api/inventory`)

| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/readiness?filter=` | INV, MAINT, SAN, ADMIN | filter: `BLOCKED` (maintenanceBlocked), `MAINTENANCE_DUE`, `CALIBRATION_OVERDUE`, `CALIBRATION_DUE_SOON`, `INSPECTION_PENDING`, `QUARANTINED`, `SANITIZATION_PENDING`, `CLEARED`, or empty = all non-retired → `AssetResponse[]` |
| GET | `/readiness/summary` | INV, MAINT, SAN, ADMIN | → `{ blocked, maintenanceDue, calibrationOverdue, calibrationDueSoon, inspectionPending, quarantined, sanitizationPending, cleared }` |
| POST | `/assets/{assetId}/readiness` | MAINT, SAN (called by maintenance-service with the forwarded JWT) | `ReadinessUpdateRequest` → `AssetResponse` |

`ReadinessUpdateRequest` (only the fields for that `checkType` are used):
```json
{ "checkType": "MAINTENANCE | CALIBRATION | INSPECTION | SANITIZATION",
  "maintenanceStatus": "CLEARED", "calibrationStatus": "VALID", "inspectionStatus": "PASSED",
  "condition": "GOOD", "referenceId": "MNT-000004", "notes": "..." }
```
Rules (port `recordMaintenanceOutcome`):
- MAINTENANCE: set maintenance_status. CLEARED → last = today, next = today + interval, condition restored to GOOD if it was NEEDS_REPAIR/DAMAGED.
- CALIBRATION: set calibration_status. VALID / DUE_SOON → last = today, next = today + interval. EXPIRED → next = yesterday.
- INSPECTION: set inspection_status, last_inspection_date = today. FAILED → condition NEEDS_REPAIR. PASSED → condition GOOD if it was NEEDS_REPAIR/DAMAGED.
- SANITIZATION: sanitization_status CERTIFIED_CLEAN, last_sanitized_date = today, optional condition.
- Then **`AssetReadinessService.recomputeOperationalStatus(asset)`** — written ONCE, used everywhere. Skip when status is RESERVED, IN_TRANSIT, IN_USE, RENTED, RETIRED, LOST. Priority: inspection FAILED → QUARANTINED; inspection PENDING (if required) → INSPECTION_PENDING; maintenance not CLEARED (if required) → MAINTENANCE; calibration EXPIRED or next date past (if required) → CALIBRATION_DUE; sanitization not CERTIFIED_CLEAN → SANITIZATION_PENDING; otherwise AVAILABLE. (Phase 6 hooks in here: a rental-pool asset that becomes AVAILABLE again is offered for rent again.)
- History `BIOMED_MAINTENANCE` / `BIOMED_CALIBRATION` / `BIOMED_INSPECTION` / `SANITIZATION_CERTIFIED` (add to `AssetEventType`), audit.
- New enum value `MaintenanceStatus.REQUIRED` is already there; Phase 3 receipt-reject sets it.

## 2. maintenance-service tables (schema `maintenance`)

- `maintenance_record`: maintenance_id PK (`MNT-000001`), asset_id, hospital_id, maintenance_type (`PREVENTIVE`, `CORRECTIVE`), outcome_status (`CLEARED`, `IN_PROGRESS`, `SCHEDULED`, `REQUIRED`), cost NUMERIC(12,2), notes, technician_id, ticket_id NULL, performed_at.
- `calibration_record`: calibration_id PK (`CAL-000001`), asset_id, result_status (`VALID`, `DUE_SOON`, `EXPIRED`, `PENDING`), certificate_no UNIQUE NULL, next_due_date, notes, technician_id, performed_at.
- `inspection_record`: inspection_id PK (`INSP-000001`), asset_id, result (`PASSED`, `FAILED`, `PENDING`), checklist_score INT 0–100, notes, inspector_id, performed_at.
- `maintenance_ticket`: ticket_id PK (`MT-000001`), asset_id, hospital_id, source (`HOSPITAL_MANAGER`, `RENTER`, `POST_RETURN`, `RECEIPT_REJECTED`, `AUTO_SCHEDULER`), rental_id NULL (Phase 6), raised_by_user_id, raised_by_role, contact_phone, issue, description, expected_date, status (`OPEN`, `IN_PROGRESS`, `COMPLETED`), assigned_technician_id, certificate_no UNIQUE NULL (`MCERT-000001`), certified_condition, completed_at, rating INT NULL (1–5), feedback, created_at, updated_at.
- `sanitization_request`: request_id PK (`SR-000001`), asset_id, hospital_id, source (`HOSPITAL_MANAGER`, `RENTER`, `POST_USE`, `POST_RETURN`, `AUTO_SCHEDULER`), rental_id NULL, raised_by_user_id, preferred_date, reason, notes, status (`PENDING`, `COMPLETED`), certificate_no NULL, created_at, completed_at.
- `sanitization_record` (certificate): sanitization_id PK (`SREC-000001`), certificate_no UNIQUE (`SAN-000001`, from a sequence — no count+1), asset_id, hospital_id, request_id NULL, protocol (default from config `app.sanitization.default-protocol`), asset_condition, notes, performed_by, performed_at.

Seed: port rows from `EquipCare_Updated/data/{maintenance-records,calibration-records,inspection-records,sanitization-records}.json` if they have data and refer to existing assets; otherwise a few demo rows for the 10 seeded assets. Rental-catalog-based rows (`EQ001`…) are NOT seeded (they come back in Phase 5/6 via linked assets).

## 3. maintenance-service endpoints (`/api/maintenance`)

maintenance-service calls inventory-service (`GET /api/inventory/assets/{id}`, `POST /api/inventory/assets/{id}/readiness`) and org-service (audit, notifications) with OpenFeign, forwarding the JWT.

### Recording outcomes (MAINT)
| Method | Path | Body → Response |
|---|---|---|
| POST | `/assets/{assetId}/maintenance` | `{ maintenanceType, outcomeStatus, cost (≥0), notes, ticketId (optional) }` → `MaintenanceRecordResponse` |
| POST | `/assets/{assetId}/calibration` | `{ resultStatus, certificateNo (required when VALID/DUE_SOON), notes }` → `CalibrationRecordResponse` |
| POST | `/assets/{assetId}/inspection` | `{ result, checklistScore (0–100), notes }` → `InspectionRecordResponse` |

Each: asset must exist and not be RETIRED/LOST/IN_TRANSIT (400). Save record → call inventory readiness (§1) → audit + notification to INV (no target hospital). Maintenance cost > 0 → ask inventory to record a `MAINTENANCE` / `CENTRAL_BIOMED` expense: add `POST /api/inventory/expenses` (MAINT) `{ expenseType, costCenter, assetId, amount, description, referenceId }` to inventory-service. If `ticketId` is given and outcome is CLEARED, the ticket moves to `IN_PROGRESS` (certification closes it, §3 tickets).

### Records (read)
| GET | `/records/maintenance?assetId=` · `/records/calibration?assetId=` · `/records/inspection?assetId=` | MAINT, INV, ADMIN; HM (only assets of own hospital → filter by hospital_id) | → record arrays newest first |
|---|---|---|---|

Record responses = table columns in camelCase + `equipmentName`, `serialNumber`. To keep lists simple, **every maintenance-service table also stores `equipment_name` and `serial_number` snapshot columns**, copied from inventory when the row is saved, so listing never needs extra calls.

### Maintenance tickets
| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/tickets?status=&assetId=` | MAINT, INV, ADMIN; HM (own hospital); EXT (own, Phase 6) | → `TicketResponse[]` |
| POST | `/tickets` | HM (asset at own hospital); EXT in Phase 6 | `{ assetId, issue, description, expectedDate, contactPhone }` → 201 |
| POST | `/tickets/{ticketId}/assign` | MAINT | `{}` (assigns the caller) → `TicketResponse` (status IN_PROGRESS) |
| POST | `/tickets/{ticketId}/certify` | MAINT | `{ certifiedCondition: EXCELLENT/GOOD/NEEDS_REPAIR, notes }` → `TicketResponse` (status COMPLETED, certificate number issued; records a CORRECTIVE maintenance record with outcome CLEARED and updates asset readiness MAINTENANCE=CLEARED) |
| POST | `/tickets/{ticketId}/feedback` | the user who raised it (Phase 6 renters) | `{ rating 1–5, feedback }` |

Creating a ticket also asks inventory to set the asset maintenance_status `REQUIRED` (readiness MAINTENANCE / REQUIRED) so it is blocked until fixed. Notification to MAINT (`/maintenance/queue`).
`TicketResponse`: columns in camelCase + `equipmentName`, `serialNumber` snapshot.

### Sanitization (SAN)
| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/sanitization/requests?status=` | SAN, INV, ADMIN; HM (own) | → `SanitizationRequestResponse[]` |
| POST | `/sanitization/requests` | HM (asset at own hospital); EXT in Phase 6 | `{ assetId, preferredDate, reason, notes }` → 201. Only creates the request; the asset's status does not change (an asset becomes SANITIZATION_PENDING only through "release for sanitization" or a rental return) |
| POST | `/sanitization/assets/{assetId}` | SAN | `{ requestId (optional), protocol (optional → config default), condition (optional), notes }` → `SanitizationRecordResponse` (issues `SAN-000001`; completes the request if given, or any PENDING request for that asset; readiness SANITIZATION) |
| GET | `/sanitization/certificates?assetId=` | SAN, INV, ADMIN; HM (own) | → `SanitizationRecordResponse[]` |
| GET | `/sanitization/queue` | SAN | → `{ assetsPending: AssetResponse[] (from inventory readiness filter SANITIZATION_PENDING), openRequests: SanitizationRequestResponse[] }` |

Also: inventory-service's Phase 2 `RELEASE_FOR_SANITIZATION` should create a `sanitization_request` with source `POST_USE` by calling maintenance-service `POST /api/maintenance/sanitization/requests/internal` (HM role allowed, `{ assetId, hospitalId, reason }`). If maintenance-service is down, the usage change still succeeds (the asset is visible in the queue through the SANITIZATION_PENDING status anyway) — log a warning.

### Dashboards
| GET | `/dashboard/maintenance-summary` | MAINT, INV, ADMIN | → `{ openTickets, inProgressTickets, completedThisMonth, recordsThisMonth, readiness: {…inventory readiness summary…} }` |
|---|---|---|---|
| GET | `/dashboard/sanitization-summary` | SAN, INV, ADMIN | → `{ pendingRequests, assetsPending, certificatesThisMonth, recentCertificates: [max 5] }` |

## 4. Gateway

Route `/api/maintenance/**` → `${MAINTENANCE_SERVICE_URL:http://localhost:8084}`.

## 5. Frontend pages in Phase 4

| Route | Page (port of) | Notes |
|---|---|---|
| `/maintenance/dashboard` | `maintenance-team/dashboard` | summary KPIs, blocked assets, open tickets |
| `/maintenance/queue` | `maintenance-queue` | sections: blocked/due assets (from `/api/inventory/readiness?filter=BLOCKED`), open tickets (assign, certify); "Record outcome" modal with type tabs MAINTENANCE / CALIBRATION / INSPECTION |
| `/maintenance/calibration` | `calibration` | assets needing calibration + filter (ALL / NEED_ACTION / VALID / EXPIRED), calibrate modal, calibration record history |
| `/maintenance/inspections` | `inspections` | inspection KPIs + table + conduct inspection modal |
| `/maintenance/certificates` | `certificates` | completed tickets with maintenance certificate numbers + certificate view modal (printable layout) |
| `/sanitization/dashboard` | `sanitization-team/dashboard` | summary KPIs, pending, recent certificates |
| `/sanitization/queue` | `sanitization-queue` | assets pending + open requests; "Sanitize & Certify" modal (protocol default, condition, notes) |
| `/sanitization/certificates` | `certificates` | certificate registry + certificate view modal |
| `/inventory/readiness` | `inventory-manager/readiness` | readiness KPIs + filter chips + asset table (open AssetDetailsDrawer) |
| `/hospital/inventory` | update | "Raise Maintenance Ticket" and "Request Sanitization" actions per asset |

New services: `maintenanceService.js`, `sanitizationService.js`, `readinessService.js`.
