# EquipCare: Backend and Database Analysis (Spring Boot microservices + PostgreSQL)

Author role: Senior Java/Spring Boot architect and PostgreSQL DBA.
Scope: read-only analysis of `C:\Users\sambh\Downloads\Equipcare Sathwik version 4.0_1\EquipCare_Updated`.
Target audience: beginner (TCS Ninja level) team. Readable over clever.

Key source files analysed:
- `shared/core.js`: `ENTITY_KEYS` (lines 22-56), `Store` (102-267), `Auth` (272-396), `Engine` (561-1284)
- `shared/rental-ui.js`: rental, logistics, return, recall, sanitization and maintenance-certificate workflows (lines 177-1451)
- `shared/shell.js`: notification filtering (lines 447-451)
- `data/*.json` (33 files) mirrored 1:1 in `shared/seed-data.js`
- Page scripts that write data directly: `group-admin/{employees,hospitals,roles}.js`, `inventory-manager/{add-equipment,categories-models,allocations,requests}.js`, `hospital-manager/{dashboard,inventory,deliveries}.js`, `hospital-manager/{rental-requests,returns,rental-history}.html`, `external-renter/{catalog-preview,equipment-details,profile-cart,rental-extension,raise-maintenance,raise-sanitization,maintenance-history}.html`, `logistics-team/{transfer-orders,in-transit}.js`, `logistics-team/{track-otp,support-tickets,scheduled-deliveries}.html`, `maintenance-team/{maintenance-queue,calibration,inspections}.js`, `sanitization-team/sanitization-queue.html`

---

## 0. The big picture (read this first)

The prototype has two separate equipment worlds that never touch each other.

| World | Registry | Used by | Status vocabulary |
|---|---|---|---|
| Internal sharing | `equipment-assets` (10 seed rows) + categories/models | Inventory Mgr, Hospital Mgr, Maintenance, Sanitization, Logistics (transfers) | UPPER_SNAKE enums (`AVAILABLE`, `IN_TRANSIT` ...) |
| External rental | `rental-catalog` (8 seed rows, ids `EQ001`...) | External Renter, Hospital Mgr, Logistics (deliveries), Maintenance, Sanitization | Free text with spaces (`"Active Rental"`, `"Pending Maint & Sanitization"`) |

Also:
- Equipment assets have `poolType = RENTAL_POOL`, but no rental-catalog row links to an asset. In the backend, a rental-catalog row should point to `equipment_asset.asset_id` (see Risk R1).
- Maintenance is split in two: `maintenance-records` (internal, `MNT-000001`) and `rental-maintenance` (tickets, `MT001`). The same goes for sanitization: `sanitization-records` (certificates) and `sanitization-requests` (queue).
- Some data files are never written by any code. `settlements` is never written at all. `logistics-support` is only ever updated to "Resolved", and no code creates a ticket. `renter-profile` is a single object shared by every renter.

---

## 1. Entities

Notation: PK = primary key, FK = foreign key. "Clean name" is the proposed Java field / SQL column (Java camelCase, SQL snake_case). Types: `String`=VARCHAR, `LocalDate`=DATE, `Instant`=TIMESTAMPTZ, `BigDecimal`=NUMERIC(14,2).

### 1.1 Naming inconsistencies found

| Problem | Where | Proposal |
|---|---|---|
| snake_case JSON keys | `hospitals` (`hospital_id`, `hospital_name`), `roles` (`role_id`), `employees` (`employee_id`, `full_name`, `hospital_id`, `role_id`, `phone_number`) | Use camelCase in Java/JSON (`hospitalId`, `fullName`) and snake_case in SQL. Let JPA's default naming strategy map between them. |
| Generic `id` PK | All rental/logistics entities (`rental-catalog`, `rental-requests`, `rental-history`, `return-requests`, `rental-maintenance`, `logistics-requests`, `logistics-deliveries`, `delivery-personnel`, `logistics-support`, `renter-cart`, `sanitization-requests`) | Use `xxxId` everywhere for consistency: `catalogItemId`, `rentalRequestId`, `rentalId`, `returnId`, `ticketId`, `logisticsRequestId`, `deliveryId`, `personnelId`, `supportTicketId`, `cartItemId`, `sanitizationRequestId` |
| The same concept has different names | `equipmentId` (rental-catalog id) vs `assetId` (equipment-assets). `sanitization-records.equipmentId` holds an **assetId** for internal assets and a **catalog id** for rental items (`core.js:1169`, `rental-ui.js:1061`) | Keep `assetId` for physical units. Rental catalog gets its own `catalogItemId` plus FK `assetId`. Sanitization records always reference `assetId`. |
| `supplier` vs `supplierName`, `warrantyExpiry` vs `warrantyExpiryDate` | asset vs catalog | `supplierName`, `warrantyExpiryDate` |
| `equipment` (name string) vs `equipmentName` | logistics-requests/deliveries | `equipmentName` |
| `renterId` points at an employee id (`EMP-0xx` / `EXT-DEMO-01`) | rental tables | Keep the name `renterId`. The FK is `employee.employee_id` (renters are users with role EXTERNAL). Better: rename employees to `app_user` (see 1.2). |
| Denormalised copies | `hospitalName`, `hospitalCode`, `equipmentName`, `renterName`, `category` stored in many rows | Drop them in DB (store IDs only). Resolve names in the service/DTO layer, or keep a small `*_snapshot` column only where a historical value matters (e.g. contract). |
| Status values with spaces/mixed case | All rental-side statuses, `sanitizationStatus` ("Certified Clean" **and** "CERTIFIED_CLEAN" both accepted, `core.js:581`) | Java enums in UPPER_SNAKE (`CERTIFIED_CLEAN`). Map the old text values during seed import. |
| ID formats vary | `REQ-2026-0001` plus a separate `requestNumber` `REQ-0001`, `EXP-2026-0001`, `ALLOC-2026-0001`, `HIST-000001`, `NOTIF-001`, `RR001`, `D001`, `SREC-0001`, `REC-0001` | Use `BIGSERIAL id` as the technical PK and a separate unique `xxx_code` business key, generated by a DB sequence plus a formatter (prefix from constants). This avoids the `nextId()` max+1 race condition. |
| `currentLocationId` holds free text ("ICU Bay 1") | asset | `currentLocationLabel` (VARCHAR) |
| Hospital `'CENTRAL'` pseudo-id | `Lookups.hospital` (`core.js:403`), allocations `sourceHospitalId='CENTRAL'` | Use NULL for "central warehouse" (as assets already do), or a real hospital row with `is_central=true`. Recommend NULL plus `custody_status=CENTRAL_WAREHOUSE`. |
| `isDemo` on every row | seed | Drop it. Use a Flyway `V2__seed_demo_data.sql` or a `dev` Spring profile loader instead. |

### 1.2 Organisation / identity entities

**Hospital** (`data/hospitals.json`, PK `hospital_id` e.g. `HOSP-001`)
| Field | Clean name | Type | Notes |
|---|---|---|---|
| hospital_id | hospitalId | String(20) PK | |
| hospital_name | hospitalName | String(150) NN | |
| hospital_code | hospitalCode | String(10) NN UNIQUE | MCGH, SJSTC... |
| address, city, state | same | String | |
| contact_phone | contactPhone | String(20) | |
| email | email | String(150) | |
| distanceFromCentralKm | distanceFromCentralKm | Integer | used to sort stock sources (`core.js:655`). Set to a hard-coded 20 on create (`group-admin/hospitals.js:44`), so make it a form input |
| status | status | enum `ACTIVE, INACTIVE` | |

**Role** (`data/roles.json`, PK `role_id`)
| Field | Clean | Type |
|---|---|---|
| role_id | roleId (code) | String(30) PK: `ROLE-ADMIN, ROLE-INV-MGR, ROLE-HOSP-MGR, ROLE-MAINT, ROLE-SANITIZATION, ROLE-LOGISTICS, ROLE-EXTERNAL` |
| role_name | roleName | String |
| description | description | Text |
| status | status | `ACTIVE, INACTIVE` |
| permissions | permissions | String[]. Normalise into a `role_permission(role_id, permission)` table |

Permission enum values (from roles.json): `MANAGE_HOSPITALS, MANAGE_ROLES, MANAGE_EMPLOYEES, MANAGE_SETTINGS, VIEW_AUDIT_LOGS, REGISTER_EQUIPMENT, EDIT_EQUIPMENT, RECLASSIFY_POOL, RETIRE_EQUIPMENT, MANAGE_CATEGORIES_MODELS, MANAGE_RESERVES, REVIEW_REQUESTS, APPROVE_ALLOCATION, MONITOR_TRANSFERS, MONITOR_READINESS, VIEW_BRANCH_INVENTORY, SUBMIT_REQUEST, CONFIRM_RECEIPT, REPORT_FAULT, VIEW_BRANCH_RESERVES, (maintenance perms), VIEW_TRANSFERS, ACCEPT_TRANSFER, DISPATCH_TRANSFER, DELIVER_TRANSFER, RECORD_TRANSPORT_EXCEPTION, VIEW_RENTAL_PREVIEW, VIEW_SANITIZATION_QUEUE, PERFORM_SANITIZATION, ISSUE_SANITIZATION_CERT, VIEW_SANITIZATION_CERTS`.
Beginner recommendation: secure endpoints by **role** (`@PreAuthorize("hasRole('INVENTORY_MANAGER')")`) and keep the permissions table for display and future use. The prototype itself mixes `assertPermission` and `assertRole`.

**Employee / User** (`data/employees.json`, PK `employee_id`). This table also holds external renters.
| Field | Clean | Type | Notes |
|---|---|---|---|
| employee_id | userId / employeeId | String(20) PK | `EMP-001`, `EXT-DEMO-01` |
| full_name | fullName | String NN | |
| email | email | String UNIQUE NN | login by email **or** id (`core.js:362`) |
| phone_number | phoneNumber | String | validated as Indian mobile number (`shared/validation.js`) |
| hospital_id | hospitalId | FK -> hospital, nullable | null = central staff or renter |
| role_id | roleId | FK -> role NN | |
| password | passwordHash | String(100) | currently `DEMO_SHA256:<hex>`. Use **BCrypt** |
| status | status | `ACTIVE, INACTIVE` | inactive users cannot log in |
| organization, address | organization, address | String | renters only |
| isExternalPreview, isDemo | drop | | |

**RenterProfile** (`data/renter-profile.json`). This is a **single object**, not a list, so every renter overwrites it (`core.js:341-353`). Proposal: a table `renter_profile(user_id PK/FK, organization, address, alternate_phone, kyc_status enum PENDING/VERIFIED/REJECTED, account_status, member_since DATE)`. `totalRentals` should be computed, not stored.

**Settings** (`data/settings.json`, a single object). Proposal: a key/value table `system_setting(setting_key PK, setting_value, value_type, updated_at, updated_by)` or one typed row. Fields: `organizationName, ownershipModel (CENTRALIZED_ORGANIZATION), externalRentalEnabled bool, autoReturnOnTransfer bool, calibrationWarningDays int (14), defaultPoolRatios {FIXED_RESERVE 50, INTERNAL_SHARING 40, RENTAL_POOL 10}, costAllocationPolicy (TRANSPORT_ONLY_SHARED), centralStorageName, lastUpdated`. **Drop `demoPassphraseHint`** (security). `group-admin/policies.js` only reads settings today. Writes need an endpoint.

### 1.3 Inventory entities

**EquipmentCategory** (`equipment-categories.json`, PK `categoryId` e.g. `CAT-CRIT`)
| categoryId PK String | categoryName | categoryCode String(5) UNIQUE (VNT, MON, DGN, RSP, EMR, INF, SRG, MOB; used in asset id `EQ-{code}-000001`) | description | calibrationApplicable bool | maintenanceApplicable bool | defaultMaintenanceIntervalDays int | defaultCalibrationIntervalDays int | defaultPoolSplit {fixed, sharing, rental} as 3 int columns `pool_split_fixed_pct, pool_split_sharing_pct, pool_split_rental_pct` | status ACTIVE/INACTIVE |

**EquipmentModel** (`equipment-models.json`, PK `modelId` e.g. `MOD-001`)
| modelId PK | categoryId FK | equipmentName | manufacturer | modelNumber | description | specifications TEXT | defaultLifespanYears int | defaultMaintenanceIntervalDays int | defaultCalibrationIntervalDays int | status |

**EquipmentAsset** (`equipment-assets.json`, PK `assetId` e.g. `EQ-VNT-000001`)
| Field | Type | Notes / enum |
|---|---|---|
| assetId | String(30) PK | generated `EQ-{categoryCode}-{6 digits}` |
| modelId | FK model | |
| serialNumber | String UNIQUE (case-insensitive) | `core.js:740` |
| ownershipType | enum `CENTRAL_ORGANIZATION` | only value used |
| currentHospitalId | FK hospital, NULL = central | |
| currentLocationId -> currentLocationLabel | String | free text |
| poolType | enum `FIXED_RESERVE, INTERNAL_SHARING, RENTAL_POOL` | |
| designatedReserveHospitalId | FK hospital nullable | required when FIXED_RESERVE |
| isShareable, isRentable, isEmergencyReserve | bool | **derived** from poolType (`core.js:791`). Compute them in the entity instead of storing |
| operationalStatus | enum `AVAILABLE, RESERVED, IN_USE, IN_TRANSIT, MAINTENANCE, INSPECTION_PENDING, CALIBRATION_DUE, QUARANTINED, RETIRED, LOST` | |
| maintenanceStatus | enum `CLEARED, SCHEDULED, IN_PROGRESS, OVERDUE, REQUIRED` | (values from statusPill map, `core.js:430-434`) |
| calibrationStatus | enum `VALID, DUE_SOON, EXPIRED, PENDING, NOT_REQUIRED` | |
| inspectionStatus / latestInspectionResult | enum `PASSED, FAILED, PENDING` | the two fields duplicate each other. Keep one |
| sanitizationStatus | enum `CERTIFIED_CLEAN, PENDING_SANITIZATION` | stored as text today |
| condition | enum `EXCELLENT, GOOD, NEEDS_REPAIR, DAMAGED, DECOMMISSIONED` | |
| currentAllocationId | FK allocation nullable | |
| custodyStatus | enum `HOSPITAL_CUSTODY, CENTRAL_WAREHOUSE, IN_TRANSIT_LOGISTICS, UNDER_INVESTIGATION` | |
| purchaseDate, manufacturingDate, warrantyExpiry | LocalDate | warranty defaults to purchase+1095 days |
| purchaseCost | BigDecimal | |
| supplier -> supplierName, invoiceDoc -> invoiceReference | String | |
| last/nextMaintenanceDate, last/nextCalibrationDate, lastSanitizedDate | LocalDate | |
| sanitizationCertificateNo | String | |
| maintenanceRequired, calibrationRequired, inspectionRequired | bool | |
| createdBy FK employee, createdAt, updatedAt | audit | use JPA `@CreatedDate`/`@LastModifiedDate` |

**HospitalReserve** (`hospital-reserves.json`, PK `reserveId` `RES-001`)
| reserveId PK | hospitalId FK | categoryId FK | modelId FK nullable (null = whole category) | minimumQuantity int | reservePercentage int 0-100 | criticality enum `CRITICAL, HIGH, MEDIUM, LOW` | effectiveDate | approvedBy FK employee | status ACTIVE/INACTIVE |

**EquipmentRequest** (`equipment-requests.json`, PK `requestId` `REQ-2026-0001`, plus `requestNumber` `REQ-0001`). Shape inferred from `core.js:1084`.
| requestId PK | requestNumber UNIQUE (merge into one code) | hospitalId FK | requestedBy FK employee | priority enum `URGENT, HIGH, NORMAL` | purpose | requiredBy LocalDate (default today+3) | status enum `PENDING, APPROVED, PARTIALLY_APPROVED, REJECTED, AWAITING_AVAILABILITY, CANCELLED` | createdAt | specialSpecifications | notes | decisionNotes | requestItems[] |
`requestItems` is an array but only index 0 is ever used. Make it a child table `equipment_request_item(id, request_id FK, category_id, model_id, quantity, fulfilled_quantity)`, or (simpler for beginners) flatten it to one item per request: `category_id, model_id, quantity, fulfilled_quantity` on the request row. **Recommendation: flatten** (see Risk R6).

**Allocation** (`allocations.json`, PK `allocationId` `ALLOC-2026-0001`, `core.js:912`)
| allocationId PK | requestId FK | sourceHospitalId FK nullable (null=central, was 'CENTRAL') | destinationHospitalId FK | modelId FK | allocatedBy FK | allocationDate | expectedDeliveryDate | status enum `PENDING_DISPATCH, IN_TRANSIT, DELIVERED_PENDING_RECEIPT, COMPLETED, CANCELLED, EXCEPTION` | allocationItems String[] -> child table `allocation_item(allocation_id, asset_id)` | notes |

**Transfer** (`transfers.json`, PK `transferId` `TRF-2026-0001`, `core.js:916`). One transfer is created per allocation (1:1).
| transferId PK | allocationId FK UNIQUE | sourceHospitalId | destinationHospitalId | logisticsEmployeeId FK nullable | assetIds[] -> `transfer_item(transfer_id, asset_id)` | vehicleDetails | pickupDate | dispatchDate | expectedDelivery | deliveredAt Instant | receivedAt Instant | receivedBy FK | receivingCondition enum `GOOD, DAMAGED` | status enum `PENDING_LOGISTICS, ASSIGNED, PICKUP_SCHEDULED, IN_TRANSIT, DELIVERED, RECEIVED, CANCELLED, EXCEPTION` | exceptionReason |
Note: `allocation_item` and `transfer_item` hold the same asset list. You can keep only `allocation_item` and join through `allocation_id`.

**AssetHistory** (`asset-history.json`, PK `historyId` `HIST-000001`)
| historyId PK | assetId FK | eventType enum `ASSET_REGISTERED, POOL_RECLASSIFIED, ASSET_RETIRED, ASSET_RESERVED, TRANSFER_RECEIVED, BIOMED_MAINTENANCE, BIOMED_CALIBRATION, BIOMED_INSPECTION, SANITIZATION_CERTIFIED, MARKED_IN_USE, RELEASED_TO_AVAILABLE, RELEASED_FOR_SANITIZATION` | fromHospitalId | toHospitalId | referenceId String | notes | performedBy FK | eventDate (use `Instant eventAt`) |

**Expense** (`expenses.json`, PK `expenseId` `EXP-2026-0001`)
| expenseId PK | expenseType enum `ACQUISITION, TRANSPORTATION, MAINTENANCE` | assetId FK | hospitalId FK nullable | transferId FK nullable | amount BigDecimal | currency `INR` (constant from config) | date | description | costCenter enum `CENTRAL_CAPEX, LOGISTICS_SHARED, CENTRAL_BIOMED` |

**Settlement** (`settlements.json`, PK `settlementId`). Never created anywhere. The status pills `SETTLED`, `PENDING_FINANCE_REVIEW` (`core.js:465-466`) hint at intent. **Clarify with the PO** (R8). Suggested: `settlement(settlement_id, hospital_id, period_start, period_end, total_amount, status PENDING_FINANCE_REVIEW/SETTLED, settled_at)`.

### 1.4 Maintenance / readiness entities

**MaintenanceRecord** (`maintenance-records.json`, PK `maintenanceId` `MNT-000001`, `core.js:804,1060,1123`)
| maintenanceId PK | assetId FK | hospitalId FK | raisedBy FK | type enum `PREVENTIVE, CORRECTIVE` | scheduledDate | completedDate | nextDueDate | technicianId FK | status enum `SCHEDULED, IN_PROGRESS, COMPLETED, OVERDUE, REQUIRED` | cost BigDecimal | notes | clearanceApproved bool |

**CalibrationRecord** (`calibration-records.json`, PK `calibrationId` `CAL-000001`)
| calibrationId PK | assetId FK | calibrationDate | nextDueDate | certificateNo | technicianId FK | result enum `PASS, PENDING, EXPIRED, DUE_SOON` | status (same as asset calibrationStatus) | notes |
`result` and `status` are redundant. Keep `status`.

**InspectionRecord** (`inspection-records.json`, PK `inspectionId` `INSP-000001`)
| inspectionId PK | assetId FK | inspectionDate | inspectorId FK | result enum `PASSED, FAILED, PENDING` | checklistScore (hard-coded "100%"/"58%" in `core.js:1114`, so make it an int 0-100 input) | notes |

**RentalMaintenanceTicket** (`rental-maintenance.json`, PK `id` `MT001`). Raised by a renter, hospital manager, auto-scheduler or return flow.
| ticketId PK | equipmentId -> catalogItemId/assetId FK | serialNumber (drop, derive) | rentalId FK nullable (sentinel strings `'RETURN'`, `'AUTO'`, `'BRANCH-UNIT'` become NULL + `source` enum) | hospitalId FK | raisedBy (free text "Name (Hospital)", use raisedByUserId FK) | raisedByRole | raisedByContact | renterId FK | assignedTechnician (text, use FK) | issue | reason | description | date -> raisedDate | expectedDate | completedDate | status enum `IN_PROGRESS, COMPLETED` (UI also shows Pending) | stage int 1-5 | certNo | rating int 0-5 | feedback |
New column `source` enum: `RENTER, HOSPITAL_MANAGER, POST_RETURN, AUTO_SCHEDULER`.

**SanitizationRecord** (certificate) (`sanitization-records.json`, PK `sanitizationId` `SREC-0001`)
| sanitizationId PK | equipmentId -> assetId FK | equipmentName (drop) | hospitalId | sanitizationDate | protocol (default "UV-C + Medical Grade Bio-Disinfection (NABH SOP)", put it in config) | performedBy FK | performedByName (drop) | certificateNo UNIQUE (`SAN-2026-0001`) | condition | status `CERTIFIED_CLEAN` | notes |

**SanitizationRequest** (queue) (`sanitization-requests.json`, PK `id` `SR001`)
| sanitizationRequestId PK | renterId FK nullable (`'SYSTEM_AUTO'` sentinel becomes NULL) | raisedBy text -> raisedByUserId + source enum | hospitalId | equipmentId FK | rentalId FK nullable (`'DIRECT'`, `'RETURN'`, `'AUTO'` sentinels) | requestDate | preferredDate | reason | notes | status enum `PENDING, COMPLETED` | certificateNo |

### 1.5 Logistics entities

**DeliveryPersonnel** (`delivery-personnel.json`, PK `id` `DP001`)
| personnelId PK | name | phone | vehicle -> vehicleNumber | vehicleType | status enum `AVAILABLE, BUSY` | currentDeliveryId FK nullable |
Note: drivers are matched **by name** (`rental-ui.js:760`). The backend must use the id.
Also unclear: drivers are not employees, while transfers use `logisticsEmployeeId` (an employee). See R9.

**LogisticsRequest** (`logistics-requests.json`, PK `id` `LR001`). This is a job for a rental delivery or a return pickup.
| logisticsRequestId PK | requestType enum `DELIVERY, RETURN_PICKUP` | referenceId (rental request id OR return id, polymorphic; split into 2 nullable FKs `rental_request_id`, `return_id`) | rentalRequestId FK | rentalHistoryId -> rentalId FK | equipmentId FK | equipment/category/hospitalName (drop) | hospitalId FK | pickupWarehouse -> pickupAddress | destination -> dropAddress | requestedBy (text) | expectedDate | priority enum `URGENT, HIGH, NORMAL` | status enum `PENDING_ASSIGNMENT, ASSIGNED, COMPLETED` | assignedDriver (name) -> personnelId FK | assignedVehicle |

**LogisticsDelivery** (`logistics-deliveries.json`, PK `id` `D001`)
| deliveryId PK | requestId -> logisticsRequestId FK | requestType | referenceId | rentalHistoryId | equipmentId | hospitalId | driver -> personnelId | vehicle | status enum `PACKED, SHIPPED, IN_TRANSIT, REACHED_DESTINATION, DELIVERED` (STAGES in `logistics-team/track-otp.html:21`) | stage int 1-5 (redundant with status; derive it from `status.ordinal()+1`) | eta (free text "04 Hours", use `expectedArrivalAt` Instant) | otp (6 digits, **store a hash**, never return it to logistics) | otpVerified bool | lastUpdated (locale string! use Instant) | notes | destination |

**LogisticsSupportTicket** (`logistics-support.json`, PK `id`). Fields from `support-tickets.html:44-49`: `supportTicketId, deliveryId FK, equipment, subject, priority, status (OPEN/RESOLVED)`. **No create flow exists.** Clarify who raises tickets (R8).

### 1.6 Rental entities

**RentalCatalogItem** (`rental-catalog.json`, PK `id` `EQ001`)
| Field | Type | Notes |
|---|---|---|
| id -> catalogItemId | PK | |
| (new) assetId | FK equipment_asset UNIQUE | link to the physical unit (R1) |
| name, category (free text: Imaging, Respiratory, Diagnostic, Mobility, Patient Care, Therapy, Monitoring), manufacturer, modelNumber, serialNumber | String | duplicate asset/model data. Remove once linked |
| purchaseDate, purchaseCost, supplierName, warrantyExpiryDate, manufacturingDate | | duplicates of the asset |
| department, location | String | |
| hospitalId FK (owner), hospitalName, hospitalCode (drop) | | |
| status | enum `AVAILABLE, RESERVED, RENTED, RETURN_REQUESTED, RETURNED_PENDING_HOSPITAL_RECEIPT, POST_RETURN_INSPECTION, MAINTENANCE` | |
| dailyRate, securityDeposit | BigDecimal | `securityDeposit` is never charged. `minRentalPeriod` int is **never enforced** (R10) |
| deliveryAvailable, isRentable, isShareable | bool | |
| poolType | always RENTAL_POOL | |
| tag, icon, description | String | `icon` is UI-only (`bi-magnet`). Keep it in the frontend |
| condition | enum `GOOD, FAIR, BAD` (different scale from the asset's) | unify with the asset condition |
| lastMaintenanceDate, nextMaintenanceDate, maintenanceIntervalDays, maintenanceCertNo, maintenanceCertifiedDate, maintenanceCertifiedBy (text "Name (EMP-007)") -> FK | | |
| maintenanceStatus | enum `CERTIFIED, MAINTENANCE_DUE` | |
| lastSanitizedDate, nextSanitizedDate, sanitizationIntervalDays, sanitizationCertificateNo, sanitizationStatus `CERTIFIED_CLEAN, PENDING_SANITIZATION` | | |
| lastCalibrationDate | | |
| pendingHospitalRelease | bool | true while a returned unit waits for maintenance and sanitization |

**RentalRequest** (`rental-requests.json`, PK `id` `RR001`, `rental-ui.js:216`)
| rentalRequestId PK | contractId (`CNT-2026-<random 4>`, **random, so it can collide**; use a sequence) | renterId FK | renterName (drop) | equipmentId -> catalogItemId FK | hospitalId FK | requestedBy -> facilityName | requestDate | startDate | endDate | durationDays int | rentalCost BigDecimal | status enum `PENDING, APPROVED, REJECTED, CANCELLED, RECALLED` | notes | decisionNotes | approvedBy FK |

**Rental (rental-history)** (`rental-history.json`, PK `id` `RH001`). This is the active contract, created on approval.
| rentalId PK | renterId FK | contractId UNIQUE | requestId FK UNIQUE | equipmentId FK | hospitalId FK | facility | startDate | endDate | totalCost | status enum `AWAITING_DISPATCH, DISPATCHED, ACTIVE, RETURN_REQUESTED, RETURNED_TO_HOSPITAL, RETURNED_PENDING_CHECKS ("Returned (Maint & Clean)"), RETURNED` | recalledReason | recalledUrgency | extensions[] -> child table `rental_extension(extension_id, rental_id, days, added_cost, new_end_date, reason, extended_on)` |

**ReturnRequest** (`return-requests.json`, PK `id` `RET001`)
| returnId PK | rentalHistoryId -> rentalId FK | requestId FK | equipmentId FK | hospitalId FK | renterId FK | requestedBy text | returnType enum `CUSTOMER_REQUEST, AUTO_DUE_DATE, HOSPITAL_RECALL` (today it is free text such as "Hospital Recall (High)") | pickupLocation | preferredDate | reason | status enum `RETURN_REQUESTED, DELIVERED_TO_HOSPITAL, PENDING_MAINT_AND_SANITIZATION, RETURNED` | createdDate | returnedToHospitalDate | hospitalReceivedBy FK | hospitalReceivedDate |

**RecallRequest** (`recall-requests.json`, PK `recallId` `REC-0001`, `rental-ui.js:1173`)
| recallId PK | equipmentId FK | rentalRequestId FK | returnRequestId FK | logisticsRequestId FK | contractId | ownerHospitalId FK | renterId FK | targetFacility | reason | urgency enum `CRITICAL, HIGH, MEDIUM, LOW` | notes | recalledBy FK | recalledAt | status (only "Pickup Scheduled with Logistics" is set, so use enum `PICKUP_SCHEDULED, COMPLETED`) | contractTerminated bool |

**RenterCartItem** (`renter-cart.json`, PK `id` = `"{userId}::{equipmentId}"`, `catalog-preview.html:133`)
| cartItemId BIGSERIAL PK | userId FK | catalogItemId FK | addedAt | UNIQUE(user_id, catalog_item_id) |
Bug: `submitRentalRequest` tries to remove the cart item with batch action `'remove'` (`rental-ui.js:240`), but `Store.batch` only supports `'delete'`, so the cart line is never removed.

### 1.7 Cross-cutting entities

**Notification** (`notifications.json`, PK `notificationId` `NOTIF-001`)
| notificationId PK | targetRoles String[] -> `notification_target_role` table, or a CSV column | targetHospitalId nullable | targetUserId nullable (read in `shell.js:449`, never written) | severity enum `INFO, WARNING, URGENT` | title | message | linkView (a frontend route, e.g. `requests.html`; map to React routes) | referenceId | read bool | createdAt |
Problem: `read` is **global**. When one Inventory Manager reads a notification, it is marked read for everyone. Use `notification_read(notification_id, user_id, read_at)`.
Note: role-targeted renter notifications (`targetRoles:['ROLE-EXTERNAL']`, `targetHospitalId:null`) reach **every** renter. They should target `targetUserId = renterId`.

**AuditLog** (`audit-logs.json`, PK `auditId` `AUD-000001`)
| auditId PK | timestamp Instant | actorId FK | actorRole | action String (e.g. `EQUIPMENT_REGISTERED, POOL_RECLASSIFIED, ASSET_RETIRED, REQUEST_REJECTED, REQUEST_AWAITING_AVAILABILITY, ALLOCATION_APPROVED, ALLOCATION_CANCELLED_PRE_DISPATCH, ALLOCATION_CANCELLED_POST_DISPATCH, TRANSFER_SCHEDULE_PICKUP, TRANSFER_DISPATCH, TRANSFER_DELIVER, TRANSFER_EXCEPTION, RECEIPT_CONFIRMED, DELIVERY_REJECTED, REQUEST_SUBMITTED, MAINT_CALIBRATION, MAINT_INSPECTION, MAINT_MAINTENANCE, ASSET_SANITIZED, HOSPITAL_ASSET_IN_USE, HOSPITAL_ASSET_AVAILABLE, HOSPITAL_ASSET_SANITIZATION_DUE`) | entity | entityId (sometimes a comma-joined list) | summary |
Rental flows (`rental-ui.js`) and admin CRUD pages write **no audit logs**. The backend should add them.

---

## 2. Business workflows

Legend: **Role** = who acts, **Guard** = validation, **Effects** = side effects. AH = asset-history row, AUD = audit log, NOTIF = notification.

### 2.1 Authentication (`core.js:318-396`)
1. **Login** (any role). Look up the user by email or employee_id (case-insensitive). Reject if status is not ACTIVE or the role is inactive. Compare the SHA-256 hash; a demo passphrase is also accepted. Save the session.
   Backend: `POST /api/auth/login` returns a JWT with claims `sub=userId, role, hospitalId`.
2. **Register external renter** (public). Reject a duplicate email. Create the user with role `ROLE-EXTERNAL`, status ACTIVE, hospital null. Overwrite renter-profile. KYC is set to "Verified" automatically (R11).
3. **Logout**: client side only (with JWT, discard the token).

### 2.2 Group Admin CRUD (`group-admin/*.js`)
- Hospitals: create (`HOSP-xxx`, distance hard-coded to 20), edit, toggle ACTIVE/INACTIVE. Inactive hospitals block new assets, requests, allocations and stock sourcing.
- Roles: create/edit permissions and status.
- Employees: create (email unique, password hashed, `EMP-xxx`), toggle status. Inactive users cannot log in.
- Policies/settings: read-only today. Audit logs: read-only view.
- Effects: none in the prototype. The backend should write AUD for all of these.

### 2.3 Equipment registration (Inventory Manager, `Engine.registerEquipmentBatch`, `core.js:718`)
Guard: perm REGISTER_EQUIPMENT; model exists; 1 <= qty <= 100; valid poolType; FIXED_RESERVE needs a real hospital; hospital ACTIVE; serials unique (within the batch and in the DB, case-insensitive).
Steps: for each unit:
- Generate `EQ-{catCode}-{seq6}`.
- Initial statuses: inspection required and not PASSED gives `INSPECTION_PENDING` (or `QUARANTINED` if FAILED); otherwise calibration required and not VALID gives `CALIBRATION_DUE`; otherwise `AVAILABLE`.
- custodyStatus: HOSPITAL_CUSTODY or CENTRAL_WAREHOUSE.
Effects:
- per unit: AH `ASSET_REGISTERED`; MaintenanceRecord PREVENTIVE SCHEDULED (if required); CalibrationRecord (if required); InspectionRecord (if required); Expense ACQUISITION / CENTRAL_CAPEX (if cost > 0)
- once: AUD `EQUIPMENT_REGISTERED`; NOTIF to INV-MGR (plus MAINT if not available)
Also: Inventory Manager creates categories, models and reserves directly (no engine logic).

### 2.4 Reclassify pool / Retire / Edit asset (Inventory Manager)
- **Reclassify** (`core.js:826`). Guard: status not in RESERVED, IN_TRANSIT, RETIRED, LOST; FIXED_RESERVE needs a hospital. Update the pool and its derived flags. AH `POOL_RECLASSIFIED`, AUD.
- **Retire** (`core.js:842`). Guard: not RESERVED or IN_TRANSIT. Set RETIRED / DECOMMISSIONED. AH `ASSET_RETIRED`, AUD. Rule: an asset with history is never deleted (`Store.validateDelete`, `core.js:152`).
- **Edit** location, condition and supplier (direct update, no audit; add one).

### 2.5 Internal equipment request -> allocation -> transfer -> receipt (core flow)

```
Hospital Mgr: submit ──> Request PENDING ──(Inv Mgr decides)──> REJECTED | AWAITING_AVAILABILITY
                                         └─ allocate assets ──> PARTIALLY_APPROVED / APPROVED
   per source hospital: Allocation PENDING_DISPATCH + Transfer PENDING_LOGISTICS; assets RESERVED
Logistics: SCHEDULE_PICKUP ─> PICKUP_SCHEDULED ─> DISPATCH ─> IN_TRANSIT ─> DELIVER ─> DELIVERED
Hospital Mgr (destination): accept ─> RECEIVED / Allocation COMPLETED / assets AVAILABLE at destination
                            reject ─> EXCEPTION, assets QUARANTINED, corrective maintenance created
```
1. **Submit request** (Hospital Mgr, `core.js:1068`). Guard: perm SUBMIT_REQUEST; user has a hospital; hospital ACTIVE; model valid; qty >= 1. Create the request PENDING (`requiredBy` default today+3). NOTIF to INV-MGR (URGENT severity if priority URGENT). AUD `REQUEST_SUBMITTED`.
2. **Find eligible stock** (Inventory Mgr, `searchEligibleStockForRequest`, `core.js:635`). Search assets not at the requesting hospital, matching the model (or category), and passing `getAssetEligibility`. Group them by source (CENTRAL first, then active hospitals sorted by distance). Compute `safeMaxPick` per source = min(assets, usable - reserveMin).
   **Eligibility rules** (`core.js:562`): hospital active; not FIXED_RESERVE or emergency; not RENTAL_POOL; status AVAILABLE; maintenance CLEARED (if required); calibration not EXPIRED/PENDING and not past due (if required); inspection PASSED (if required); condition not NEEDS_REPAIR/DAMAGED/DECOMMISSIONED; sanitization Certified Clean.
   **Reserve rule** (`core.js:602`): for active reserve rules matching hospital+category(+model): requiredMin = max(minimumQuantity, ceil(total x pct/100)). `total` counts non-rental, non-retired, non-lost assets at the hospital in that category. `usable` = total minus assets in RESERVED, MAINTENANCE, QUARANTINED, CALIBRATION_DUE, INSPECTION_PENDING, IN_TRANSIT (minus the excluded ones). The rule is violated if usable < requiredMin.
3. **Decide** (Inventory Mgr, `processRequestDecision`, `core.js:856`). Guard: perm APPROVE_ALLOCATION; destination hospital ACTIVE.
   - REJECTED / AWAITING_AVAILABILITY: update the status and decisionNotes. NOTIF to the requesting hospital's HOSP-MGR. AUD.
   - Allocate (selected asset ids): count <= remaining need; each asset eligible and not already at the destination; per source, the reserve must not be breached after removal. Group by source. Per source: Allocation `PENDING_DISPATCH` + Transfer `PENDING_LOGISTICS` (eta = given date, else requiredBy, else today+2). Each asset becomes RESERVED with `currentAllocationId` set, plus AH `ASSET_RESERVED`. The request's fulfilledQuantity increases, giving status APPROVED or PARTIALLY_APPROVED. NOTIF to LOGISTICS + HOSP-MGR. AUD `ALLOCATION_APPROVED`.
4. **Cancel allocation** (Inventory Mgr, `core.js:954`). Not allowed when COMPLETED or RECEIVED.
   - Pre-dispatch (transfer in PENDING_LOGISTICS, ASSIGNED, PICKUP_SCHEDULED): assets go back to AVAILABLE; allocation and transfer become CANCELLED; the request's fulfilledQuantity is reverted (status PARTIALLY_APPROVED or PENDING).
   - Post-dispatch: allocation and transfer become EXCEPTION.
   - AUD either way.
5. **Logistics actions** (role LOGISTICS, `updateTransferLogistics`, `core.js:980`):
   - SCHEDULE_PICKUP: only from PENDING_LOGISTICS. Set employee, vehicle and pickupDate; status PICKUP_SCHEDULED. (Hard-coded default vehicle `MedVan-03`, move it to config.)
   - DISPATCH: from PENDING_LOGISTICS or PICKUP_SCHEDULED. **Re-check readiness** per asset (calibration, maintenance, inspection, sanitization). Transfer IN_TRANSIT, allocation IN_TRANSIT, assets IN_TRANSIT / custody IN_TRANSIT_LOGISTICS.
   - DELIVER: only from IN_TRANSIT. Transfer DELIVERED (deliveredAt, condition), allocation DELIVERED_PENDING_RECEIPT. If transportCost > 0, create an Expense TRANSPORTATION / LOGISTICS_SHARED (the UI hard-codes cost 160, `transfer-orders.js:37`). NOTIF to HOSP-MGR (destination) + INV-MGR.
   - EXCEPTION: transfer and allocation EXCEPTION. If exceptionType = LOST: assets LOST / UNDER_INVESTIGATION, and the request fulfilment is reverted.
   - AUD `TRANSFER_{action}` in every case.
   - `ASSIGNED` status exists but no action sets it.
6. **Confirm receipt** (destination Hospital Mgr, `core.js:1036`). Guard: perm CONFIRM_RECEIPT; user.hospitalId == destination; transfer DELIVERED.
   - Accept: transfer RECEIVED (receivedAt, receivedBy); allocation COMPLETED; assets move to the destination hospital, location "{code} Receiving Pool", HOSPITAL_CUSTODY, AVAILABLE, allocation cleared; AH `TRANSFER_RECEIVED`. Ownership stays central. **No auto-return** (setting `autoReturnOnTransfer=false`).
   - Reject: transfer EXCEPTION (DAMAGED), allocation EXCEPTION, request fulfilment reverted; assets QUARANTINED, inspection FAILED, condition DAMAGED; a CORRECTIVE MaintenanceRecord IN_PROGRESS per asset; NOTIF URGENT to INV-MGR + MAINT.
   - AUD either way.

### 2.6 Hospital asset usage (Hospital Mgr, `setHospitalAssetUsage`, `core.js:1177`)
Guard: role HOSP-MGR; asset at the user's hospital; not RENTAL_POOL; not RETIRED, LOST, IN_TRANSIT, RESERVED.
- START_USE: requires AVAILABLE and every readiness check. Status IN_USE (ward location). AH `MARKED_IN_USE`, AUD.
- RELEASE_AVAILABLE: from IN_USE to AVAILABLE. AH, AUD.
- RELEASE_FOR_SANITIZATION: from IN_USE to INSPECTION_PENDING with sanitization "Pending Sanitization". AH, NOTIF to SANITIZATION (hospital), AUD.

### 2.7 Biomedical outcomes, internal (Maintenance role, `recordMaintenanceOutcome`, `core.js:1091`)
- CALIBRATION(result VALID/DUE_SOON/EXPIRED...): set calibrationStatus. lastCalibrationDate = today (unless EXPIRED). nextDue = today + model interval (EXPIRED forces today-5). CalibrationRecord.
- INSPECTION(result PASSED/FAILED/PENDING): set the status. FAILED sets condition NEEDS_REPAIR; PASS restores GOOD. InspectionRecord.
- MAINTENANCE(status CLEARED/...): CLEARED sets last=today and next=today+interval, and restores the condition. MaintenanceRecord (COMPLETED or the given status). If cost > 0, Expense MAINTENANCE / CENTRAL_BIOMED.
- **Recompute operationalStatus** (unless RESERVED, IN_TRANSIT, IN_USE, RETIRED, LOST), checking in priority order: inspection FAILED gives QUARANTINED; inspection PENDING gives INSPECTION_PENDING; maintenance not CLEARED gives MAINTENANCE; calibration expired gives CALIBRATION_DUE; sanitization not clean gives INSPECTION_PENDING; otherwise AVAILABLE.
  This is the **single most reusable rule**. Implement it once as `AssetReadinessService.recomputeOperationalStatus(asset)`.
- Effects: AH `BIOMED_{type}`, NOTIF to INV-MGR, AUD.

### 2.8 Sanitization, internal asset (Sanitization role, `recordSanitizationOutcome`, `core.js:1146`)
Set sanitization Certified Clean, lastSanitizedDate, and certNo `SAN-{yyyy}-{n}` (n = count+1, which can collide). Recompute the status (same rule, minus the sanitization step). SanitizationRecord, AH `SANITIZATION_CERTIFIED`, NOTIF to INV-MGR, AUD.

### 2.9 External rental lifecycle (`rental-ui.js`)

```
Renter: add to cart (optional) ─> submit request ─> RentalRequest PENDING, catalog RESERVED
 ├─ Renter cancels (PENDING only) ─> CANCELLED, catalog AVAILABLE
 ├─ Owning Hosp Mgr rejects ─> REJECTED, catalog AVAILABLE, NOTIF renter
 └─ Owning Hosp Mgr approves ─> APPROVED; Rental(history) AWAITING_DISPATCH; LogisticsRequest DELIVERY PENDING_ASSIGNMENT
Logistics assigns driver ─> LogisticsRequest ASSIGNED; Delivery IN_TRANSIT(stage 3) + OTP; Rental DISPATCHED; driver BUSY
Logistics advances stages (Packed..Reached) ─> verifies OTP ─> Delivery DELIVERED; LR COMPLETED; catalog RENTED; Rental ACTIVE; driver AVAILABLE
Renter extends (ACTIVE) ─> endDate/cost updated immediately (no approval)
Return trigger: renter request | auto at endDate | hospital recall
 ─> ReturnRequest RETURN_REQUESTED; Rental RETURN_REQUESTED; catalog RETURN_REQUESTED; LR RETURN_PICKUP
Logistics assign + OTP ─> Return DELIVERED_TO_HOSPITAL; Rental RETURNED_TO_HOSPITAL; catalog RETURNED_PENDING_HOSPITAL_RECEIPT (maint due, sanitization pending)
Owning Hosp Mgr confirms receipt ─> Return PENDING_MAINT_AND_SANITIZATION; Rental "Returned (Maint & Clean)"; catalog POST_RETURN_INSPECTION;
                                   creates RentalMaintenanceTicket + SanitizationRequest
Maintenance certifies + Sanitization certifies (any order) ─> when both are done and condition != BAD: catalog AVAILABLE, Return RETURNED, Rental RETURNED (auto-promote)
 (Hosp Mgr manual "mark available" fallback, same checks)
```
Step details:
1. **Bookable check** (`isUnitBookable`, `rental-ui.js:177`): isRentable, status Available, sanitization Certified Clean, maintenance Certified, condition not Bad.
2. **Submit** (role EXTERNAL, `rental-ui.js:192`): end >= start. duration = max(1, round(days)). cost = duration x dailyRate. contractId is random (fix this). Catalog becomes RESERVED. NOTIF to HOSP-MGR of the owning hospital. **Not checked:** minRentalPeriod, date overlap with other bookings, deposit.
3. **Cancel** (renter owner, PENDING only, `:264`).
4. **Decide** (Hospital Mgr of the owning hospital, PENDING only, `:290`). Approve creates rental-history + logistics-request (priority Urgent) + NOTIF to LOGISTICS. Reject gives NOTIF to EXTERNAL.
5. **Assign dispatch** (LOGISTICS, LR must be PENDING_ASSIGNMENT, `:714`): creates a Delivery with a random 6-digit OTP, status "In Transit", stage 3. A delivery sets Rental to DISPATCHED. The driver (found by name) becomes BUSY.
6. **Stage updates** (`track-otp.html:113-121`): manual stage 1-5. Note that a manual "Delivered" stage can be set without the OTP; the OTP flow must be the only way to reach DELIVERED.
7. **Complete with OTP** (LOGISTICS, `:774`). The OTP must match.
   - Delivery: catalog RENTED, Rental ACTIVE, NOTIF to EXTERNAL + HOSP-MGR.
   - Return: see diagram. NOTIF to HOSP-MGR.
   - Driver becomes AVAILABLE.
   Note: the renter (customer) should hold the OTP. Today logistics can see it (R12).
8. **Extend** (renter, `rental-extension.html:102`): updates endDate, duration and cost on the request and rental, and appends an extension. NOTIF to HOSP-MGR. No approval and no availability check (R10).
9. **Return pickup by renter** (`scheduleReturnPickup`, `:408`): Rental must be ACTIVE. Creates ReturnRequest + LR RETURN_PICKUP (Normal priority). NOTIF to LOGISTICS + HOSP-MGR.
10. **Auto return** (`syncExpiredRentalReturns`, `:603`): runs on every page load in the browser. For an ACTIVE rental with endDate < today, it creates the return + LR (High priority) and sets catalog `pendingHospitalRelease`. NOTIF to LOGISTICS + EXTERNAL + HOSP-MGR. Backend: a `@Scheduled` daily job. `syncMissingReturnPickups` (`:515`) is a data-repair routine and is **not needed** in the backend.
11. **Recall** (Hospital Mgr of the owning hospital, `:1150`): Rental must be ACTIVE. Creates RecallRequest + ReturnRequest (type recall) + LR (Urgent if urgency is Critical/High, otherwise High). Rental RETURN_REQUESTED, catalog RETURN_REQUESTED, RentalRequest RECALLED. NOTIF to LOGISTICS + EXTERNAL.
12. **Confirm return at hospital** (Hospital Mgr, return must be DELIVERED_TO_HOSPITAL, `:896`): creates a RentalMaintenanceTicket (IN_PROGRESS, stage 2) + SanitizationRequest (PENDING). NOTIF to MAINT + SANITIZATION.
13. **Maintenance certification** (MAINT, `performMaintenanceCertification`, `:1294`; **no role check in code**): certNo is random `MNT-2026-xxxx`. Catalog: maintenance Certified, dates, condition. Condition Bad puts catalog into MAINTENANCE status and keeps the ticket IN_PROGRESS stage 4. Otherwise the open tickets become COMPLETED stage 5. If pendingHospitalRelease (or status MAINTENANCE) and sanitization is clean, auto-promote to AVAILABLE and close the return and rental. NOTIF accordingly.
14. **Sanitization certification** (SANITIZATION, `performSanitization`, `:1049`; **no role check**): SanitizationRecord. Catalog: certified clean, next date = today + interval. Pending sanitization requests become COMPLETED. If pendingHospitalRelease, maintenance Certified and condition not Bad, auto-promote. Bad puts catalog into MAINTENANCE plus a NOTIF.
15. **Manual release** (Hospital Mgr, `markReturnedUnitAvailable`, `:1009`): requires both certifications and condition not Bad.
16. **Auto-scheduler** (`runAutoScheduler`, `:1386`, button on the maintenance and sanitization queues): for catalog items whose nextSanitizedDate or nextMaintenanceDate <= today and that have no open request, create a SanitizationRequest or RentalMaintenanceTicket. Backend: a `@Scheduled` daily cron (keep a manual trigger endpoint too).
17. **Renter tickets**: raise maintenance (`raise-maintenance.html`) or sanitization (`raise-sanitization.html`) for their rental, and rate a completed ticket (`maintenance-history.html:128`). Hospital Mgr can also raise a maintenance ticket for a branch catalog unit (`hospital-manager/dashboard.js:67`).
18. **Logistics support**: mark a ticket resolved (nothing creates tickets).

Audit gap: none of the rental steps write audit logs. Add AUD in the backend.

---

## 3. Proposed PostgreSQL schema

### 3.1 Conventions
- One PostgreSQL instance, **one schema per service** (`auth`, `org`, `inventory`, `maintenance`, `logistics`, `rental`, `notify`). Each service owns its Flyway folder (`db/migration`) and uses `spring.flyway.schemas=<schema>`, with `spring.jpa.properties.hibernate.default_schema=<schema>`.
- PK: keep the readable business codes as `VARCHAR` PKs (`HOSP-001`, `EQ-VNT-000001`). This makes seed import trivial and is easy to debug. Generate new codes from a **Postgres sequence** (`SELECT nextval('inventory.asset_seq')`) formatted in Java, never max+1.
  (Alternative: BIGSERIAL id + unique code. For beginners, VARCHAR business PKs are simpler with this data.)
- **Real FKs only inside a schema.** Cross-schema references are plain `VARCHAR` id columns with an index, and they are validated via REST (no FK constraint), so services stay independent.
- Enums are stored as `VARCHAR(40)` + `@Enumerated(EnumType.STRING)` (not PG native enums, which are easier for beginners to migrate). Optional `CHECK` constraints.
- Every table has `created_at TIMESTAMPTZ DEFAULT now()`, `updated_at TIMESTAMPTZ`, and `version INT` (optimistic locking via `@Version`, which matters for asset status races).
- Money: `NUMERIC(14,2)`. Dates: `DATE`. Timestamps: `TIMESTAMPTZ`.

### 3.2 Migration files (Flyway naming)
```
auth-service/src/main/resources/db/migration/
  V1__create_auth_tables.sql
  V2__seed_demo_users.sql            (BCrypt hashes, dev only; or load via a CommandLineRunner in profile "dev")
org-service/.../V1__create_org_tables.sql
org-service/.../V2__seed_hospitals_roles_settings.sql
inventory-service/.../V1__create_inventory_tables.sql
inventory-service/.../V2__seed_categories_models_assets_reserves.sql
maintenance-service/.../V1__create_maintenance_tables.sql
logistics-service/.../V1__create_logistics_tables.sql
logistics-service/.../V2__seed_delivery_personnel.sql
rental-service/.../V1__create_rental_tables.sql
rental-service/.../V2__seed_rental_catalog.sql
notification-service/.../V1__create_notification_audit_tables.sql
```
Rule: never edit an applied migration. Add `V3__...` instead.

### 3.3 Tables (DDL sketch)

```sql
-- ===================== schema auth (auth-service) =====================
CREATE TABLE auth.app_user (
  user_id        VARCHAR(20) PRIMARY KEY,          -- EMP-001 / EXT-0001
  full_name      VARCHAR(150) NOT NULL,
  email          VARCHAR(150) NOT NULL UNIQUE,
  phone_number   VARCHAR(20),
  password_hash  VARCHAR(100) NOT NULL,            -- BCrypt
  role_code      VARCHAR(30)  NOT NULL,            -- ROLE-ADMIN ... (validated vs org.role)
  hospital_id    VARCHAR(20),                      -- cross-service ref to org.hospital
  status         VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMPTZ DEFAULT now(), updated_at TIMESTAMPTZ
);
CREATE INDEX ix_user_role ON auth.app_user(role_code);
CREATE INDEX ix_user_hospital ON auth.app_user(hospital_id);

CREATE TABLE auth.renter_profile (
  user_id VARCHAR(20) PRIMARY KEY REFERENCES auth.app_user(user_id),
  organization VARCHAR(150), address VARCHAR(300), alternate_phone VARCHAR(20),
  kyc_status VARCHAR(15) NOT NULL DEFAULT 'PENDING', account_status VARCHAR(15) DEFAULT 'ACTIVE',
  member_since DATE DEFAULT CURRENT_DATE
);

-- ===================== schema org (org-service) =====================
CREATE TABLE org.hospital (
  hospital_id VARCHAR(20) PRIMARY KEY, hospital_name VARCHAR(150) NOT NULL,
  hospital_code VARCHAR(10) NOT NULL UNIQUE, address VARCHAR(300), city VARCHAR(80), state VARCHAR(80),
  contact_phone VARCHAR(20), email VARCHAR(150), distance_from_central_km INT,
  status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE', created_at TIMESTAMPTZ DEFAULT now(), updated_at TIMESTAMPTZ
);
CREATE TABLE org.role (
  role_code VARCHAR(30) PRIMARY KEY, role_name VARCHAR(100) NOT NULL, description TEXT,
  status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE'
);
CREATE TABLE org.role_permission (
  role_code VARCHAR(30) REFERENCES org.role(role_code), permission VARCHAR(50),
  PRIMARY KEY (role_code, permission)
);
CREATE TABLE org.system_setting (
  setting_key VARCHAR(60) PRIMARY KEY, setting_value VARCHAR(500) NOT NULL,
  value_type VARCHAR(10) NOT NULL,  -- STRING/INT/BOOLEAN
  updated_by VARCHAR(20), updated_at TIMESTAMPTZ
);
-- Option: employee master data could live here and auth only keeps credentials.
-- For beginners: keep ONE user table in auth (simpler). See section 4.

-- ===================== schema inventory (inventory-service) =====================
CREATE TABLE inventory.equipment_category (
  category_id VARCHAR(20) PRIMARY KEY, category_name VARCHAR(100) NOT NULL,
  category_code VARCHAR(5) NOT NULL UNIQUE, description TEXT,
  calibration_applicable BOOLEAN NOT NULL, maintenance_applicable BOOLEAN NOT NULL,
  default_maintenance_interval_days INT, default_calibration_interval_days INT,
  pool_split_fixed_pct INT, pool_split_sharing_pct INT, pool_split_rental_pct INT,
  status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE'
);
CREATE TABLE inventory.equipment_model (
  model_id VARCHAR(20) PRIMARY KEY,
  category_id VARCHAR(20) NOT NULL REFERENCES inventory.equipment_category(category_id),
  equipment_name VARCHAR(150) NOT NULL, manufacturer VARCHAR(100), model_number VARCHAR(100),
  description TEXT, specifications TEXT, default_lifespan_years INT,
  default_maintenance_interval_days INT, default_calibration_interval_days INT,
  status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE'
);
CREATE INDEX ix_model_category ON inventory.equipment_model(category_id);

CREATE TABLE inventory.equipment_asset (
  asset_id VARCHAR(30) PRIMARY KEY,
  model_id VARCHAR(20) NOT NULL REFERENCES inventory.equipment_model(model_id),
  serial_number VARCHAR(80) NOT NULL,
  ownership_type VARCHAR(30) NOT NULL DEFAULT 'CENTRAL_ORGANIZATION',
  current_hospital_id VARCHAR(20),            -- NULL = central warehouse (ref org.hospital)
  current_location_label VARCHAR(150),
  pool_type VARCHAR(20) NOT NULL,             -- FIXED_RESERVE / INTERNAL_SHARING / RENTAL_POOL
  designated_reserve_hospital_id VARCHAR(20),
  operational_status VARCHAR(25) NOT NULL,
  maintenance_status VARCHAR(20) NOT NULL, calibration_status VARCHAR(20) NOT NULL,
  inspection_status VARCHAR(20) NOT NULL, sanitization_status VARCHAR(25) NOT NULL,
  condition VARCHAR(20) NOT NULL, custody_status VARCHAR(25) NOT NULL,
  current_allocation_id VARCHAR(30),
  maintenance_required BOOLEAN NOT NULL, calibration_required BOOLEAN NOT NULL, inspection_required BOOLEAN NOT NULL,
  purchase_date DATE, manufacturing_date DATE, purchase_cost NUMERIC(14,2), supplier_name VARCHAR(150),
  warranty_expiry_date DATE, invoice_reference VARCHAR(60),
  last_maintenance_date DATE, next_maintenance_date DATE,
  last_calibration_date DATE, next_calibration_date DATE,
  last_sanitized_date DATE, sanitization_certificate_no VARCHAR(30),
  created_by VARCHAR(20), created_at TIMESTAMPTZ DEFAULT now(), updated_at TIMESTAMPTZ, version INT DEFAULT 0
);
CREATE UNIQUE INDEX ux_asset_serial ON inventory.equipment_asset(UPPER(serial_number));
CREATE INDEX ix_asset_hospital_status ON inventory.equipment_asset(current_hospital_id, operational_status);
CREATE INDEX ix_asset_model ON inventory.equipment_asset(model_id);
CREATE INDEX ix_asset_pool ON inventory.equipment_asset(pool_type);
CREATE INDEX ix_asset_next_cal ON inventory.equipment_asset(next_calibration_date);

CREATE TABLE inventory.hospital_reserve (
  reserve_id VARCHAR(20) PRIMARY KEY, hospital_id VARCHAR(20) NOT NULL,
  category_id VARCHAR(20) NOT NULL REFERENCES inventory.equipment_category(category_id),
  model_id VARCHAR(20) REFERENCES inventory.equipment_model(model_id),
  minimum_quantity INT NOT NULL DEFAULT 0, reserve_percentage INT NOT NULL DEFAULT 0 CHECK (reserve_percentage BETWEEN 0 AND 100),
  criticality VARCHAR(10) NOT NULL, effective_date DATE, approved_by VARCHAR(20), status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE'
);
CREATE INDEX ix_reserve_hosp_cat ON inventory.hospital_reserve(hospital_id, category_id);

CREATE TABLE inventory.equipment_request (
  request_id VARCHAR(20) PRIMARY KEY,           -- REQ-2026-0001 (drop separate request_number)
  hospital_id VARCHAR(20) NOT NULL, requested_by VARCHAR(20) NOT NULL,
  category_id VARCHAR(20) NOT NULL REFERENCES inventory.equipment_category(category_id),
  model_id VARCHAR(20) REFERENCES inventory.equipment_model(model_id),
  quantity INT NOT NULL CHECK (quantity > 0), fulfilled_quantity INT NOT NULL DEFAULT 0,
  priority VARCHAR(10) NOT NULL, purpose VARCHAR(300), required_by DATE,
  special_specifications TEXT, notes TEXT, decision_notes TEXT,
  status VARCHAR(25) NOT NULL, created_at TIMESTAMPTZ DEFAULT now(), updated_at TIMESTAMPTZ, version INT DEFAULT 0
);
CREATE INDEX ix_req_hospital_status ON inventory.equipment_request(hospital_id, status);

CREATE TABLE inventory.allocation (
  allocation_id VARCHAR(20) PRIMARY KEY,
  request_id VARCHAR(20) NOT NULL REFERENCES inventory.equipment_request(request_id),
  source_hospital_id VARCHAR(20),               -- NULL = central
  destination_hospital_id VARCHAR(20) NOT NULL,
  model_id VARCHAR(20) REFERENCES inventory.equipment_model(model_id),
  allocated_by VARCHAR(20) NOT NULL, allocation_date DATE NOT NULL, expected_delivery_date DATE,
  status VARCHAR(30) NOT NULL, notes TEXT, created_at TIMESTAMPTZ DEFAULT now(), updated_at TIMESTAMPTZ
);
CREATE TABLE inventory.allocation_item (
  allocation_id VARCHAR(20) REFERENCES inventory.allocation(allocation_id),
  asset_id VARCHAR(30) REFERENCES inventory.equipment_asset(asset_id),
  PRIMARY KEY (allocation_id, asset_id)
);
-- Transfer is kept in inventory (see section 4: transfers are tightly coupled to asset status)
CREATE TABLE inventory.transfer (
  transfer_id VARCHAR(20) PRIMARY KEY,
  allocation_id VARCHAR(20) NOT NULL UNIQUE REFERENCES inventory.allocation(allocation_id),
  source_hospital_id VARCHAR(20), destination_hospital_id VARCHAR(20) NOT NULL,
  logistics_employee_id VARCHAR(20), vehicle_details VARCHAR(150),
  pickup_date DATE, dispatch_date DATE, expected_delivery DATE,
  delivered_at TIMESTAMPTZ, received_at TIMESTAMPTZ, received_by VARCHAR(20),
  receiving_condition VARCHAR(15), status VARCHAR(25) NOT NULL, exception_reason TEXT,
  created_at TIMESTAMPTZ DEFAULT now(), updated_at TIMESTAMPTZ, version INT DEFAULT 0
);
CREATE INDEX ix_transfer_status ON inventory.transfer(status);
CREATE INDEX ix_transfer_dest ON inventory.transfer(destination_hospital_id);

CREATE TABLE inventory.asset_history (
  history_id BIGSERIAL PRIMARY KEY,
  asset_id VARCHAR(30) NOT NULL REFERENCES inventory.equipment_asset(asset_id),
  event_type VARCHAR(40) NOT NULL, from_hospital_id VARCHAR(20), to_hospital_id VARCHAR(20),
  reference_id VARCHAR(40), notes TEXT, performed_by VARCHAR(20), event_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_hist_asset ON inventory.asset_history(asset_id, event_at DESC);

CREATE TABLE inventory.expense (
  expense_id VARCHAR(20) PRIMARY KEY, expense_type VARCHAR(20) NOT NULL,
  asset_id VARCHAR(30), hospital_id VARCHAR(20), transfer_id VARCHAR(20),
  amount NUMERIC(14,2) NOT NULL, currency CHAR(3) NOT NULL DEFAULT 'INR',
  expense_date DATE NOT NULL, description VARCHAR(300), cost_center VARCHAR(30)
);
CREATE INDEX ix_expense_type_date ON inventory.expense(expense_type, expense_date);
CREATE TABLE inventory.settlement (   -- placeholder, confirm with PO
  settlement_id VARCHAR(20) PRIMARY KEY, hospital_id VARCHAR(20), period_start DATE, period_end DATE,
  total_amount NUMERIC(14,2), status VARCHAR(25), settled_at TIMESTAMPTZ
);

-- ===================== schema maintenance (maintenance-service) =====================
CREATE TABLE maintenance.maintenance_record (
  maintenance_id VARCHAR(20) PRIMARY KEY, asset_id VARCHAR(30) NOT NULL, hospital_id VARCHAR(20),
  raised_by VARCHAR(20), maintenance_type VARCHAR(15) NOT NULL, scheduled_date DATE, completed_date DATE,
  next_due_date DATE, technician_id VARCHAR(20), status VARCHAR(15) NOT NULL, cost NUMERIC(14,2) DEFAULT 0,
  notes TEXT, clearance_approved BOOLEAN DEFAULT FALSE, created_at TIMESTAMPTZ DEFAULT now()
);
CREATE INDEX ix_mnt_asset ON maintenance.maintenance_record(asset_id);
CREATE INDEX ix_mnt_status ON maintenance.maintenance_record(status);
CREATE TABLE maintenance.calibration_record (
  calibration_id VARCHAR(20) PRIMARY KEY, asset_id VARCHAR(30) NOT NULL, calibration_date DATE,
  next_due_date DATE, certificate_no VARCHAR(50), technician_id VARCHAR(20), status VARCHAR(15) NOT NULL, notes TEXT
);
CREATE INDEX ix_cal_asset ON maintenance.calibration_record(asset_id);
CREATE TABLE maintenance.inspection_record (
  inspection_id VARCHAR(20) PRIMARY KEY, asset_id VARCHAR(30) NOT NULL, inspection_date DATE NOT NULL,
  inspector_id VARCHAR(20), result VARCHAR(10) NOT NULL, checklist_score INT, notes TEXT
);
CREATE INDEX ix_insp_asset ON maintenance.inspection_record(asset_id);
CREATE TABLE maintenance.maintenance_ticket (          -- was rental-maintenance (MT001)
  ticket_id VARCHAR(20) PRIMARY KEY, asset_id VARCHAR(30), catalog_item_id VARCHAR(20),
  rental_id VARCHAR(20), hospital_id VARCHAR(20), source VARCHAR(20) NOT NULL,
  raised_by_user_id VARCHAR(20), raised_by_role VARCHAR(50), raised_by_contact VARCHAR(20),
  renter_id VARCHAR(20), assigned_technician_id VARCHAR(20),
  issue VARCHAR(200) NOT NULL, reason VARCHAR(200), description TEXT,
  raised_date DATE NOT NULL, expected_date DATE, completed_date DATE,
  status VARCHAR(15) NOT NULL, stage INT, certificate_no VARCHAR(30), rating INT CHECK (rating BETWEEN 0 AND 5), feedback TEXT
);
CREATE INDEX ix_ticket_status ON maintenance.maintenance_ticket(status);
CREATE TABLE maintenance.sanitization_request (
  sanitization_request_id VARCHAR(20) PRIMARY KEY, asset_id VARCHAR(30), catalog_item_id VARCHAR(20),
  rental_id VARCHAR(20), hospital_id VARCHAR(20), source VARCHAR(20) NOT NULL,
  raised_by_user_id VARCHAR(20), renter_id VARCHAR(20), request_date DATE NOT NULL, preferred_date DATE,
  reason VARCHAR(200), notes TEXT, status VARCHAR(15) NOT NULL, certificate_no VARCHAR(30)
);
CREATE TABLE maintenance.sanitization_record (
  sanitization_id VARCHAR(20) PRIMARY KEY, asset_id VARCHAR(30), catalog_item_id VARCHAR(20), hospital_id VARCHAR(20),
  sanitization_date DATE NOT NULL, protocol VARCHAR(200), performed_by VARCHAR(20) NOT NULL,
  certificate_no VARCHAR(30) NOT NULL UNIQUE, condition VARCHAR(20), status VARCHAR(20) NOT NULL, notes TEXT
);

-- ===================== schema logistics (logistics-service) =====================
CREATE TABLE logistics.delivery_personnel (
  personnel_id VARCHAR(10) PRIMARY KEY, name VARCHAR(100) NOT NULL, phone VARCHAR(20),
  vehicle_number VARCHAR(20), vehicle_type VARCHAR(50), status VARCHAR(10) NOT NULL DEFAULT 'AVAILABLE',
  current_delivery_id VARCHAR(20)
);
CREATE TABLE logistics.logistics_request (
  logistics_request_id VARCHAR(20) PRIMARY KEY, request_type VARCHAR(15) NOT NULL,  -- DELIVERY/RETURN_PICKUP
  rental_request_id VARCHAR(20), rental_id VARCHAR(20), return_id VARCHAR(20),
  catalog_item_id VARCHAR(20) NOT NULL, hospital_id VARCHAR(20) NOT NULL,
  pickup_address VARCHAR(300), drop_address VARCHAR(300), requested_by VARCHAR(150),
  expected_date DATE, priority VARCHAR(10) NOT NULL, status VARCHAR(20) NOT NULL,
  assigned_personnel_id VARCHAR(10) REFERENCES logistics.delivery_personnel(personnel_id), assigned_vehicle VARCHAR(20),
  created_at TIMESTAMPTZ DEFAULT now()
);
CREATE INDEX ix_lr_status ON logistics.logistics_request(status);
CREATE TABLE logistics.delivery (
  delivery_id VARCHAR(20) PRIMARY KEY,
  logistics_request_id VARCHAR(20) NOT NULL UNIQUE REFERENCES logistics.logistics_request(logistics_request_id),
  personnel_id VARCHAR(10) REFERENCES logistics.delivery_personnel(personnel_id), vehicle_number VARCHAR(20),
  status VARCHAR(25) NOT NULL, expected_arrival_at TIMESTAMPTZ,
  otp_hash VARCHAR(100) NOT NULL, otp_verified BOOLEAN NOT NULL DEFAULT FALSE, otp_attempts INT DEFAULT 0,
  notes TEXT, updated_at TIMESTAMPTZ
);
CREATE TABLE logistics.support_ticket (
  support_ticket_id VARCHAR(20) PRIMARY KEY, delivery_id VARCHAR(20) REFERENCES logistics.delivery(delivery_id),
  subject VARCHAR(200) NOT NULL, description TEXT, priority VARCHAR(10), status VARCHAR(10) NOT NULL DEFAULT 'OPEN',
  raised_by VARCHAR(20), created_at TIMESTAMPTZ DEFAULT now(), resolved_at TIMESTAMPTZ
);

-- ===================== schema rental (rental-service) =====================
CREATE TABLE rental.catalog_item (
  catalog_item_id VARCHAR(20) PRIMARY KEY, asset_id VARCHAR(30) UNIQUE,  -- link to inventory asset
  name VARCHAR(150) NOT NULL, category VARCHAR(50), manufacturer VARCHAR(100), model_number VARCHAR(100),
  serial_number VARCHAR(80), department VARCHAR(100), location VARCHAR(150),
  hospital_id VARCHAR(20) NOT NULL,
  status VARCHAR(40) NOT NULL, condition VARCHAR(10) NOT NULL,
  daily_rate NUMERIC(14,2) NOT NULL, security_deposit NUMERIC(14,2), min_rental_days INT DEFAULT 1,
  delivery_available BOOLEAN DEFAULT TRUE, is_rentable BOOLEAN DEFAULT TRUE, tag VARCHAR(80), description TEXT,
  maintenance_status VARCHAR(20), maintenance_interval_days INT, last_maintenance_date DATE, next_maintenance_date DATE,
  maintenance_cert_no VARCHAR(30), maintenance_certified_date DATE, maintenance_certified_by VARCHAR(20),
  sanitization_status VARCHAR(25), sanitization_interval_days INT, last_sanitized_date DATE, next_sanitized_date DATE,
  sanitization_certificate_no VARCHAR(30), last_calibration_date DATE, manufacturing_date DATE,
  purchase_date DATE, purchase_cost NUMERIC(14,2), supplier_name VARCHAR(150), warranty_expiry_date DATE,
  pending_hospital_release BOOLEAN NOT NULL DEFAULT FALSE, version INT DEFAULT 0
);
CREATE INDEX ix_catalog_hosp_status ON rental.catalog_item(hospital_id, status);
CREATE TABLE rental.cart_item (
  cart_item_id BIGSERIAL PRIMARY KEY, user_id VARCHAR(20) NOT NULL,
  catalog_item_id VARCHAR(20) NOT NULL REFERENCES rental.catalog_item(catalog_item_id),
  added_at TIMESTAMPTZ DEFAULT now(), UNIQUE (user_id, catalog_item_id)
);
CREATE TABLE rental.rental_request (
  rental_request_id VARCHAR(20) PRIMARY KEY, contract_id VARCHAR(20) NOT NULL UNIQUE,
  renter_id VARCHAR(20) NOT NULL, catalog_item_id VARCHAR(20) NOT NULL REFERENCES rental.catalog_item(catalog_item_id),
  hospital_id VARCHAR(20) NOT NULL, facility_name VARCHAR(150), request_date DATE NOT NULL,
  start_date DATE NOT NULL, end_date DATE NOT NULL, duration_days INT NOT NULL, rental_cost NUMERIC(14,2) NOT NULL,
  status VARCHAR(20) NOT NULL, notes TEXT, decision_notes TEXT, approved_by VARCHAR(20),
  created_at TIMESTAMPTZ DEFAULT now(), CHECK (end_date >= start_date)
);
CREATE INDEX ix_rr_renter ON rental.rental_request(renter_id);
CREATE INDEX ix_rr_hosp_status ON rental.rental_request(hospital_id, status);
CREATE TABLE rental.rental (               -- was rental-history
  rental_id VARCHAR(20) PRIMARY KEY, contract_id VARCHAR(20) NOT NULL UNIQUE,
  rental_request_id VARCHAR(20) NOT NULL UNIQUE REFERENCES rental.rental_request(rental_request_id),
  renter_id VARCHAR(20) NOT NULL, catalog_item_id VARCHAR(20) NOT NULL REFERENCES rental.catalog_item(catalog_item_id),
  hospital_id VARCHAR(20) NOT NULL, facility_name VARCHAR(150), start_date DATE NOT NULL, end_date DATE NOT NULL,
  total_cost NUMERIC(14,2) NOT NULL, status VARCHAR(30) NOT NULL,
  recalled_reason TEXT, recalled_urgency VARCHAR(10), version INT DEFAULT 0
);
CREATE INDEX ix_rental_status_end ON rental.rental(status, end_date);
CREATE TABLE rental.rental_extension (
  extension_id BIGSERIAL PRIMARY KEY, rental_id VARCHAR(20) NOT NULL REFERENCES rental.rental(rental_id),
  extra_days INT NOT NULL CHECK (extra_days > 0), added_cost NUMERIC(14,2) NOT NULL,
  new_end_date DATE NOT NULL, reason TEXT, extended_on DATE NOT NULL DEFAULT CURRENT_DATE
);
CREATE TABLE rental.return_request (
  return_id VARCHAR(20) PRIMARY KEY, rental_id VARCHAR(20) NOT NULL REFERENCES rental.rental(rental_id),
  catalog_item_id VARCHAR(20) NOT NULL, hospital_id VARCHAR(20) NOT NULL, renter_id VARCHAR(20) NOT NULL,
  return_type VARCHAR(20) NOT NULL, requested_by VARCHAR(150), pickup_location VARCHAR(300), preferred_date DATE,
  reason TEXT, status VARCHAR(35) NOT NULL, created_date DATE NOT NULL,
  returned_to_hospital_date DATE, hospital_received_by VARCHAR(20), hospital_received_date DATE
);
CREATE TABLE rental.recall_request (
  recall_id VARCHAR(20) PRIMARY KEY, rental_id VARCHAR(20) NOT NULL REFERENCES rental.rental(rental_id),
  return_id VARCHAR(20) REFERENCES rental.return_request(return_id), logistics_request_id VARCHAR(20),
  owner_hospital_id VARCHAR(20) NOT NULL, renter_id VARCHAR(20), reason TEXT NOT NULL, urgency VARCHAR(10) NOT NULL,
  notes TEXT, recalled_by VARCHAR(20) NOT NULL, recalled_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  status VARCHAR(25) NOT NULL, contract_terminated BOOLEAN DEFAULT TRUE
);

-- ===================== schema notify (notification-service) =====================
CREATE TABLE notify.notification (
  notification_id BIGSERIAL PRIMARY KEY, target_roles VARCHAR(200),     -- CSV of role codes, simple for beginners
  target_hospital_id VARCHAR(20), target_user_id VARCHAR(20),
  severity VARCHAR(10) NOT NULL, title VARCHAR(200) NOT NULL, message TEXT,
  link_view VARCHAR(100), reference_id VARCHAR(40), created_at TIMESTAMPTZ DEFAULT now()
);
CREATE INDEX ix_notif_hosp ON notify.notification(target_hospital_id, created_at DESC);
CREATE INDEX ix_notif_user ON notify.notification(target_user_id, created_at DESC);
CREATE TABLE notify.notification_read (
  notification_id BIGINT REFERENCES notify.notification(notification_id), user_id VARCHAR(20),
  read_at TIMESTAMPTZ DEFAULT now(), PRIMARY KEY (notification_id, user_id)
);
CREATE TABLE notify.audit_log (
  audit_id BIGSERIAL PRIMARY KEY, event_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  actor_id VARCHAR(20), actor_role VARCHAR(30), action VARCHAR(60) NOT NULL,
  entity VARCHAR(60), entity_id VARCHAR(300), summary TEXT, source_service VARCHAR(30)
);
CREATE INDEX ix_audit_time ON notify.audit_log(event_at DESC);
CREATE INDEX ix_audit_actor ON notify.audit_log(actor_id);
CREATE INDEX ix_audit_entity ON notify.audit_log(entity, entity_id);
```

---

## 4. Microservice split (recommended for beginners)

### 4.1 Recommendation: 6 business services + 1 gateway (+ optional Eureka)

| # | Service | Port | Schema | Owns | Why separate |
|---|---|---|---|---|---|
| 0 | **api-gateway** (Spring Cloud Gateway) | 8080 | none | routing `/api/{service}/**`, CORS, JWT validation (optional) | React calls one URL. CORS lives in one place. |
| 1 | **auth-service** | 8081 | `auth` | app_user, renter_profile, login, register, JWT issue, user CRUD for admin | Security isolated. Easy first service to build. |
| 2 | **org-service** | 8082 | `org` | hospitals, roles, permissions, settings | Small, CRUD only. A good second service for learning. |
| 3 | **inventory-service** | 8083 | `inventory` | categories, models, assets, reserves, requests, allocations, **transfers**, asset history, expenses, settlements, readiness/eligibility | The heart of the business rules. Allocation, transfer and asset status change **in one transaction**, so keep them together. |
| 4 | **maintenance-service** | 8084 | `maintenance` | maintenance/calibration/inspection records, maintenance tickets, sanitization requests and certificates, auto-scheduler | Biomed and cleaning teams. Calls inventory or rental to update asset/catalog readiness. |
| 5 | **logistics-service** | 8085 | `logistics` | delivery personnel, logistics requests (rental delivery/return jobs), deliveries + OTP, support tickets | Rental-side transport. |
| 6 | **rental-service** | 8086 | `rental` | catalog, cart, rental requests, rentals, extensions, returns, recalls, auto-return scheduler | The external marketplace. |
| 7 | **notification-service** (notifications + audit log) | 8087 | `notify` | notifications, read receipts, audit log | Every service posts to it. One place to query. |

Decisions and justification:
- **Transfers stay in inventory-service, not logistics.** Internal transfers change asset status at every step (RESERVED, IN_TRANSIT, AVAILABLE/QUARANTINED) and revert request fulfilment. Splitting them would force distributed transactions or sagas, which are far too hard for beginners. Logistics staff call inventory endpoints `/api/inventory/transfers/{id}/dispatch` etc. Logistics-service only handles the rental delivery/return jobs (OTP).
- **Merge sanitization into maintenance-service.** Same pattern (queue, then certificate, then readiness update). Fewer services.
- **Notification + audit in one small service.** Alternative for an even simpler start: a shared library module `common-audit` that writes to each service's own `audit_log` table. But the admin audit page needs a single view, so a central service is cleaner.
- **Should it be fewer?** If the team struggles, a valid "phase 1" is **3 services**: auth (+org), inventory (+maintenance), rental (+logistics), plus the gateway. The package structure stays the same, so splitting later is mechanical. Recommend starting with this order of build: auth, org, inventory, maintenance, logistics, rental, notification.

### 4.2 Eureka? Config server?
- **Eureka: optional, skip it at first.** With fixed localhost ports, the gateway routes and Feign clients can use URLs from `application.yml` (`services.inventory.url: http://localhost:8083`). Add Eureka later as a learning exercise. It is just `@EnableEurekaServer` plus `lb://inventory-service` URIs.
- **Spring Cloud Config: skip.** Use per-service `application.yml` + `application-dev.yml` and environment variables for secrets.
- **Kafka/RabbitMQ: skip.** Use synchronous REST (OpenFeign) for cross-service calls. Notifications can be fire-and-forget Feign calls wrapped in try/catch (log on failure), so a notification outage never breaks a business action.

### 4.3 Database strategy
- **One PostgreSQL instance, one database `equipcare`, schema-per-service.** Each service connects with its own DB user that only has rights on its schema (`GRANT ALL ON SCHEMA inventory TO inventory_user`). This gives isolation without running 7 Postgres containers.
- **No cross-schema joins or FKs.** Cross-service references store only the ID (`hospital_id VARCHAR`).
- To show names (e.g. hospital name in an asset list), the service either:
  - (a) calls org-service via Feign and caches the result (`@Cacheable`, hospitals rarely change), or
  - (b) returns IDs and lets React resolve names from a `GET /api/org/hospitals` call it already made. **Recommend (b) for lists, and (a) only where a business rule needs it** (e.g. "hospital must be ACTIVE").

### 4.4 Cross-service calls (OpenFeign) map

| Caller | Callee | Why |
|---|---|---|
| auth | org | validate role exists/active and hospital exists at user creation / login |
| inventory | org | hospital ACTIVE check, distanceFromCentralKm, settings.calibrationWarningDays |
| inventory | notification | notifications + audit |
| maintenance | inventory | `PATCH /internal/assets/{id}/readiness` (maintenance/calibration/inspection/sanitization outcome), which then recomputes operationalStatus inside inventory |
| maintenance | rental | `PATCH /internal/catalog/{id}/maintenance-certified` and `/sanitization-certified` (auto-promote logic lives in rental) |
| rental | logistics | create DELIVERY / RETURN_PICKUP job |
| logistics | rental | callback on OTP verified: `POST /internal/rentals/{id}/delivered` or `/return-arrived` |
| rental | maintenance | create post-return ticket + sanitization request |
| all | notification | `POST /api/notifications`, `POST /api/audit-logs` |

Rule: put readiness logic where the data lives. Inventory owns `recomputeOperationalStatus`, and rental owns `tryAutoPromote(catalogItem)`. Maintenance only reports outcomes.
Internal endpoints use the `/internal/**` prefix, are not exposed via the gateway, and are protected by forwarding the user JWT (simplest approach: a Feign `RequestInterceptor` copies the `Authorization` header).

---

## 5. REST API list (via gateway `http://localhost:8080`)

Role short names: ADMIN, INV (Inventory Mgr), HM (Hospital Mgr), MAINT, SAN, LOG, EXT (External Renter), ANY = any authenticated user.
All list endpoints support `?page=0&size=20&sort=createdAt,desc` and simple filters.

### 5.1 auth-service `/api/auth`, `/api/users`
| Method | Path | Request DTO / Response DTO | Roles |
|---|---|---|---|
| POST | /api/auth/login | `LoginRequest{username(email or id), password}` -> `LoginResponse{token, expiresIn, user: UserDto{userId, fullName, email, role, hospitalId}}` | public |
| POST | /api/auth/register | `RenterRegisterRequest{fullName, organization, email, phoneNumber, address, password}` -> `UserDto` | public |
| GET | /api/auth/me | -> `UserDto` | ANY |
| PUT | /api/users/me | `UpdateProfileRequest{phoneNumber, address, alternatePhone, organization}` -> `UserDto` (profile-cart page) | ANY |
| PUT | /api/users/me/password | `ChangePasswordRequest{oldPassword, newPassword}` | ANY |
| GET | /api/users | filters role, hospitalId, status -> `Page<UserDto>` | ADMIN |
| POST | /api/users | `CreateUserRequest{fullName, email, phoneNumber, roleCode, hospitalId, password}` -> `UserDto` | ADMIN |
| PUT | /api/users/{id} | `UpdateUserRequest` | ADMIN |
| PATCH | /api/users/{id}/status | `StatusRequest{status}` | ADMIN |
| GET | /api/users/{id}/renter-profile | -> `RenterProfileDto` | ADMIN, EXT(self) |

### 5.2 org-service `/api/org`
| Method | Path | DTOs | Roles |
|---|---|---|---|
| GET | /api/org/hospitals | ?status -> `List<HospitalDto>` | ANY |
| GET | /api/org/hospitals/{id} | `HospitalDto` | ANY |
| POST | /api/org/hospitals | `HospitalRequest{hospitalName, hospitalCode, address, city, state, contactPhone, email, distanceFromCentralKm}` | ADMIN |
| PUT | /api/org/hospitals/{id} | `HospitalRequest` | ADMIN |
| PATCH | /api/org/hospitals/{id}/status | `StatusRequest` | ADMIN |
| GET | /api/org/roles | `List<RoleDto{roleCode, roleName, description, status, permissions[]}>` | ADMIN (also ANY for dropdowns) |
| POST/PUT | /api/org/roles, /api/org/roles/{code} | `RoleRequest` | ADMIN |
| GET | /api/org/permissions | `List<String>` (enum values) | ADMIN |
| GET | /api/org/settings | `SettingsDto` | ANY |
| PUT | /api/org/settings | `SettingsDto` | ADMIN |

### 5.3 inventory-service `/api/inventory`
| Method | Path | DTOs | Roles |
|---|---|---|---|
| GET | /categories | `List<CategoryDto>` | ANY staff |
| POST | /categories | `CategoryRequest` | INV |
| PUT | /categories/{id} | `CategoryRequest` | INV |
| GET | /models | ?categoryId -> `List<ModelDto>` | ANY staff |
| POST/PUT | /models, /models/{id} | `ModelRequest` | INV |
| GET | /assets | filters hospitalId, poolType, operationalStatus, modelId, categoryId, q -> `Page<AssetSummaryDto>` | INV, MAINT, SAN, LOG; HM (forced to own hospital) |
| GET | /assets/{id} | `AssetDetailDto` (+ eligibility{eligible, reasons[]}) | same |
| GET | /assets/{id}/history | `List<AssetHistoryDto>` | same |
| POST | /assets/batch | `RegisterAssetsRequest{modelId, quantity, poolType, hospitalId, serialNumbers[], conditions[], purchaseDate, purchaseCost, supplierName, warrantyExpiryDate, invoiceReference, maintenanceRequired, calibrationRequired, inspectionRequired, maintenanceIntervalDays, calibrationIntervalDays, initialInspectionStatus, initialCalibrationStatus, locationLabel}` -> `List<AssetSummaryDto>` | INV |
| PUT | /assets/{id} | `UpdateAssetRequest{locationLabel, condition, supplierName}` | INV |
| POST | /assets/{id}/reclassify | `ReclassifyRequest{poolType, designatedHospitalId, reason}` | INV |
| POST | /assets/{id}/retire | `ReasonRequest{reason}` | INV |
| POST | /assets/{id}/usage | `UsageRequest{action: START_USE/RELEASE_AVAILABLE/RELEASE_FOR_SANITIZATION, wardLocation, notes}` | HM (own hospital) |
| GET | /readiness | ?filter=CAL_OVERDUE/CAL_DUE_SOON/MAINTENANCE/BLOCKED/CLEARED -> `Page<AssetSummaryDto>` | INV, MAINT |
| GET | /dashboard/alerts | `List<AlertDto{severity, title, detail, link}>` | INV |
| GET | /dashboard/summary | KPI counts | INV, HM |
| GET | /reserves | ?hospitalId -> `List<ReserveDto + evaluation{requiredMin, remaining, violated}>` | INV, HM(own) |
| POST/PUT | /reserves, /reserves/{id} | `ReserveRequest{hospitalId, categoryId, modelId, minimumQuantity, reservePercentage, criticality, effectiveDate}` | INV |
| GET | /requests | ?status, hospitalId -> `Page<EquipmentRequestDto>` | INV; HM(own) |
| POST | /requests | `CreateEquipmentRequest{modelId, quantity, priority, purpose, requiredBy, specialSpecifications, notes}` | HM |
| GET | /requests/{id}/eligible-stock | `EligibleStockDto{sources[{sourceId, sourceName, distanceKm, safeMaxPick, reserveNote, assets[]}], totalEligible}` | INV |
| POST | /requests/{id}/decision | `RequestDecision{decision: ALLOCATE/REJECTED/AWAITING_AVAILABILITY, assetIds[], notes, expectedDeliveryDate}` -> `DecisionResultDto{allocations[], transfers[]}` | INV |
| GET | /allocations | `Page<AllocationDto>` | INV |
| POST | /allocations/{id}/cancel | `ReasonRequest` | INV |
| GET | /transfers | ?status, destinationHospitalId -> `Page<TransferDto>` | INV, LOG; HM(own dest) |
| GET | /transfers/{id} | `TransferDto` | INV, LOG, HM |
| POST | /transfers/{id}/schedule-pickup | `SchedulePickupRequest{logisticsEmployeeId, vehicleDetails, pickupDate}` | LOG |
| POST | /transfers/{id}/dispatch | `DispatchRequest{vehicleDetails}` | LOG |
| POST | /transfers/{id}/deliver | `DeliverRequest{condition, transportCost}` | LOG |
| POST | /transfers/{id}/exception | `TransferExceptionRequest{exceptionType: LOST/OTHER, reason}` | LOG |
| POST | /transfers/{id}/receipt | `ReceiptRequest{accept, condition, notes}` | HM (destination) |
| GET | /expenses | ?type, from, to -> `Page<ExpenseDto>` | INV, ADMIN |
| PATCH | /internal/assets/{id}/readiness | `ReadinessUpdate{type, result/status, dates, certificateNo, condition}` | internal (maintenance-service) |

### 5.4 maintenance-service `/api/maintenance`
| Method | Path | DTOs | Roles |
|---|---|---|---|
| GET | /queue | blocked/due assets (calls inventory) | MAINT |
| POST | /assets/{assetId}/maintenance | `MaintenanceOutcomeRequest{status, type, cost, notes, raisedBy}` -> `MaintenanceRecordDto` | MAINT |
| POST | /assets/{assetId}/calibration | `CalibrationOutcomeRequest{result, certificateNo, notes}` | MAINT |
| POST | /assets/{assetId}/inspection | `InspectionOutcomeRequest{result, checklistScore, notes}` | MAINT |
| GET | /records/maintenance, /records/calibration, /records/inspection | ?assetId -> lists | MAINT, INV, HM |
| GET | /tickets | ?status, hospitalId, renterId -> `Page<TicketDto>` | MAINT, INV, HM(own), EXT(own) |
| POST | /tickets | `CreateTicketRequest{catalogItemId/assetId, rentalId, issue, reason, description, expectedDate, contact}` | EXT, HM |
| POST | /tickets/{id}/certify | `CertifyMaintenanceRequest{condition, notes}` -> `{certificateNo}` | MAINT |
| POST | /tickets/{id}/feedback | `FeedbackRequest{rating 1-5, feedback}` | EXT (own) |
| GET | /sanitization/requests | ?status -> list | SAN |
| POST | /sanitization/requests | `CreateSanitizationRequest{catalogItemId, rentalId, preferredDate, reason, notes}` | EXT, HM |
| POST | /sanitization/catalog/{catalogItemId} | `SanitizeRequest{requestId, protocol, condition, notes}` -> `SanitizationRecordDto` | SAN |
| POST | /sanitization/assets/{assetId} | `SanitizeRequest{protocol, notes}` -> `SanitizationRecordDto` | SAN |
| GET | /sanitization/certificates | ?assetId/catalogItemId | SAN, HM, EXT, INV |
| GET | /certificates | maintenance certificates | MAINT, HM |
| POST | /scheduler/run | -> `{created}` (manual trigger of the auto-scheduler) | MAINT, SAN |

### 5.5 logistics-service `/api/logistics`
| Method | Path | DTOs | Roles |
|---|---|---|---|
| GET | /personnel | `List<PersonnelDto>` | LOG |
| POST/PUT | /personnel, /personnel/{id} | `PersonnelRequest` | LOG (or ADMIN) |
| GET | /requests | ?status, type -> `Page<LogisticsRequestDto>` | LOG |
| GET | /requests/{id} | `LogisticsRequestDto` | LOG |
| POST | /requests/{id}/assign | `AssignDispatchRequest{personnelId, vehicleNumber, expectedArrivalAt, notes}` -> `DeliveryDto` (no OTP in the response) | LOG |
| GET | /deliveries | ?status -> list | LOG; EXT (own, with OTP visible only to the renter) |
| PATCH | /deliveries/{id}/stage | `StageRequest{status: PACKED/SHIPPED/IN_TRANSIT/REACHED_DESTINATION}` (DELIVERED not allowed here) | LOG |
| PATCH | /deliveries/{id}/notes | `NotesRequest` | LOG |
| POST | /deliveries/{id}/verify-otp | `OtpRequest{otp}` -> `DeliveryDto` | LOG |
| GET | /support-tickets | list | LOG |
| POST | /support-tickets | `SupportTicketRequest{deliveryId, subject, description, priority}` | EXT, HM, LOG |
| PATCH | /support-tickets/{id}/resolve | | LOG |
| GET | /reports/summary | KPI counts | LOG |
| POST | /internal/requests | `CreateLogisticsJob{type, rentalRequestId, rentalId, returnId, catalogItemId, hospitalId, pickupAddress, dropAddress, expectedDate, priority}` | internal (rental) |

### 5.6 rental-service `/api/rental`
| Method | Path | DTOs | Roles |
|---|---|---|---|
| GET | /catalog | ?category, condition, available, q, hospitalId -> `Page<CatalogItemDto>` (includes `bookable` flag) | EXT, HM, INV |
| GET | /catalog/{id} | `CatalogItemDetailDto` (+ certificates, history) | EXT, HM |
| POST/PUT | /catalog, /catalog/{id} | `CatalogItemRequest` (link to assetId) | HM (own) / INV, to clarify |
| GET | /cart | `List<CartItemDto>` | EXT |
| POST | /cart | `AddToCartRequest{catalogItemId}` | EXT |
| DELETE | /cart/{catalogItemId} | | EXT |
| GET | /requests | EXT: own; HM: own hospital -> `Page<RentalRequestDto>` | EXT, HM |
| POST | /requests | `CreateRentalRequest{catalogItemId, startDate, endDate, facilityName, notes}` -> `RentalRequestDto` | EXT |
| POST | /requests/{id}/cancel | | EXT (own) |
| POST | /requests/{id}/decision | `RentalDecisionRequest{approve, notes}` | HM (owning hospital) |
| GET | /rentals | EXT own / HM own hospital -> `Page<RentalDto>` | EXT, HM |
| GET | /rentals/{id} | `RentalDto` (+ extensions) | EXT, HM |
| POST | /rentals/{id}/extend | `ExtendRentalRequest{newEndDate, reason}` -> `RentalDto` | EXT (own) |
| POST | /rentals/{id}/return | `ReturnPickupRequest{preferredDate, pickupLocation, reason}` -> `ReturnRequestDto` | EXT (own) |
| POST | /rentals/{id}/recall | `RecallRequest{reason, urgency, notes}` -> `RecallDto` | HM (owning) |
| GET | /returns | ?status -> list | HM (own), EXT (own) |
| POST | /returns/{id}/confirm-receipt | `ReceiptNotesRequest{notes}` | HM (owning) |
| POST | /catalog/{id}/release | (manual mark available) | HM (owning) |
| GET | /recalls | list | HM |
| GET | /reports/summary | revenue, utilisation | HM |
| POST | /internal/rentals/{id}/delivered, /internal/returns/{id}/arrived | callbacks from logistics | internal |
| PATCH | /internal/catalog/{id}/maintenance-certified, /sanitization-certified | callbacks from maintenance | internal |

### 5.7 notification-service `/api/notifications`, `/api/audit-logs`
| Method | Path | DTOs | Roles |
|---|---|---|---|
| GET | /api/notifications | for the current user (role + hospital + userId match) -> `Page<NotificationDto{..., read}>` | ANY |
| GET | /api/notifications/unread-count | `{count}` | ANY |
| POST | /api/notifications/{id}/read | | ANY |
| POST | /api/notifications/read-all | | ANY |
| POST | /internal/notifications | `CreateNotificationRequest{targetRoles[], targetHospitalId, targetUserId, severity, title, message, linkView, referenceId}` | internal |
| GET | /api/audit-logs | ?actorId, action, entity, from, to -> `Page<AuditLogDto>` | ADMIN |
| POST | /internal/audit-logs | `CreateAuditLogRequest{actorId, actorRole, action, entity, entityId, summary}` | internal |

---

## 6. Common concerns

### 6.1 Maven multi-module layout
```
equipcare-backend/
  pom.xml                      (parent: Spring Boot 3.3.x, Java 17 or 21, dependencyManagement incl. spring-cloud BOM)
  common-lib/                  (plain jar: ApiError, PageResponse<T>, GlobalExceptionHandler base, JwtUtil, RoleConstants, enums shared by many services, NotFound/BusinessException)
  api-gateway/
  auth-service/
  org-service/
  inventory-service/
  maintenance-service/
  logistics-service/
  rental-service/
  notification-service/
  docker-compose.yml           (postgres:16 + optional pgadmin)
  db/init/01-schemas.sql       (CREATE SCHEMA + per-service users)
```
Package layout inside each service (same everywhere, so it is easy to navigate):
```
com.equipcare.inventory
  InventoryServiceApplication.java
  config/        (SecurityConfig, FeignConfig, AppProperties @ConfigurationProperties)
  controller/    (AssetController, RequestController, TransferController ...)
  service/       (AssetService, RequestAllocationService, TransferService, ReadinessService, ReserveService)
  repository/    (AssetRepository extends JpaRepository<EquipmentAsset, String> ...)
  entity/        (EquipmentAsset, Allocation ...)
  enums/         (OperationalStatus, PoolType ...)
  dto/request/ , dto/response/
  mapper/        (hand-written static mappers. Skip MapStruct to keep things simple)
  client/        (OrgClient, NotificationClient: @FeignClient)
  exception/     (domain exceptions)
  scheduler/     (only in rental and maintenance)
```
Dependencies per service: `spring-boot-starter-web, -data-jpa, -validation, -security, postgresql, flyway-core, flyway-database-postgresql, lombok (optional; agree as a team), spring-cloud-starter-openfeign, jjwt (io.jsonwebtoken), springdoc-openapi-starter-webmvc-ui` (Swagger UI at `/swagger-ui.html`, a big help for beginners).

### 6.2 Ports (put them in each `application.yml`, never in code)
| Service | Port |
|---|---|
| React dev server (Vite) | 5173 (or CRA 3000) |
| api-gateway | 8080 |
| auth | 8081 |
| org | 8082 |
| inventory | 8083 |
| maintenance | 8084 |
| logistics | 8085 |
| rental | 8086 |
| notification | 8087 |
| eureka (optional) | 8761 |
| PostgreSQL | 5432 |

### 6.3 JWT auth flow
1. React `POST /api/auth/login`. auth-service validates with BCrypt and returns a JWT signed with HS256. Claims: `sub=userId, role=ROLE-HOSP-MGR, hospitalId=HOSP-001, name`. Expiry from `app.jwt.expiration-minutes` (e.g. 480).
2. React stores the token (memory or localStorage, which is acceptable for training) and sends `Authorization: Bearer <token>`.
3. **Every service** validates the token itself with the shared secret (`app.jwt.secret` from an env var `JWT_SECRET`). Use a small `JwtAuthFilter extends OncePerRequestFilter` from `common-lib` that sets `UsernamePasswordAuthenticationToken` with authority `ROLE_HOSPITAL_MANAGER`. The gateway just forwards. (Gateway-only validation is also possible, but per-service validation is simpler to reason about and safer.)
4. Role mapping: keep role codes as constants. Map `ROLE-HOSP-MGR` to the Spring authority `ROLE_HOSP_MGR`, because hyphens are awkward in SpEL. Or rename the codes to `GROUP_ADMIN, INVENTORY_MANAGER, HOSPITAL_MANAGER, MAINTENANCE, SANITIZATION, LOGISTICS, EXTERNAL_RENTER` (recommended; the seed import maps the old codes).
5. Authorisation: `@PreAuthorize("hasRole('INVENTORY_MANAGER')")` on controller methods. **Data scoping** (Hospital Mgr only sees own hospital; Renter only own rentals) goes in the service layer using a `CurrentUser` helper that reads `hospitalId`/`userId` from the token. Never trust a hospitalId sent in the request body.
6. Feign calls forward the incoming Authorization header via a `RequestInterceptor`. For scheduler jobs (no user), use a service token or a `X-Internal-Key` header from config.

### 6.4 CORS
Configure it **once in the gateway** (`spring.cloud.gateway.globalcors.cors-configurations.'[/**]'.allowedOrigins: ${FRONTEND_URL:http://localhost:5173}`, methods GET/POST/PUT/PATCH/DELETE/OPTIONS, allowedHeaders `*`, allowCredentials true). If React calls services directly during early development (no gateway yet), add a `WebMvcConfigurer` CORS bean in common-lib, driven by `app.cors.allowed-origins`. Alternatively use the Vite dev proxy (`server.proxy['/api'] = 'http://localhost:8080'`), which avoids CORS entirely in dev.

### 6.5 Global exception handling
`@RestControllerAdvice GlobalExceptionHandler` (in common-lib, extended per service):
- `ResourceNotFoundException` -> 404
- `BusinessRuleException` (e.g. "Reserve breach prevented...", "Dispatch blocked...") -> 409 or 422
- `AccessDeniedException` -> 403
- `MethodArgumentNotValidException` -> 400 with field errors
- `ObjectOptimisticLockingFailureException` -> 409 "Record was changed by someone else, refresh"
- `FeignException` -> 502/503
- fallback -> 500

Response body: `ApiError{timestamp, status, error, message, path, fieldErrors[]}`. React shows `message` in the existing toast. The prototype's error messages (`throw new Error(...)` in core.js) can be reused almost verbatim. Put them in a `messages.properties` or a constants class.

### 6.6 Validation (jakarta.validation)
On request DTOs: `@NotBlank`, `@Email`, `@Pattern(regexp="^[6-9]\\d{9}$")` (same as `shared/validation.js`), `@Min(1) @Max(100)` for batch quantity, `@FutureOrPresent` for dates, `@Size`. Controller methods take `@Valid @RequestBody`. Cross-field rules (endDate >= startDate, FIXED_RESERVE needs hospitalId) go in the service layer, or in a custom `@ValidDateRange` annotation if the team is comfortable.

### 6.7 Pagination
Controllers accept `Pageable` (`@PageableDefault(size = 20, sort = "createdAt", direction = DESC)`) and return a simple `PageResponse<T>{content, page, size, totalElements, totalPages}` from common-lib (do not return raw Spring `Page`; its JSON is noisy). Filtering: derived query methods for simple cases (`findByCurrentHospitalIdAndOperationalStatus`). Use `JpaSpecificationExecutor` only on the asset list if there are many optional filters.

### 6.8 Audit logging and history
- A helper `AuditClient.log(action, entity, entityId, summary)` in common-lib that fills actor info from the SecurityContext and calls notification-service. Call it at the end of each service method (after the DB save). Wrap it in try/catch so an audit failure never rolls back business data, or use `@TransactionalEventListener(phase = AFTER_COMMIT)` if the team is ready.
- AssetHistory stays **inside** inventory-service in the same transaction as the asset update (it is business data, not an audit log).
- Use JPA auditing (`@EnableJpaAuditing`, `@CreatedDate`, `@LastModifiedDate`, `@CreatedBy` with an `AuditorAware` that reads the JWT) for createdAt/updatedAt/createdBy columns.

### 6.9 Transactions and concurrency
- Annotate each workflow method with `@Transactional` (e.g. `processRequestDecision`, which saves allocations, transfers, asset updates, history and request in one transaction, just like `Store.batch`).
- Add `@Version` on `EquipmentAsset`, `EquipmentRequest`, `Transfer`, `CatalogItem`, `Rental` to stop two managers allocating the same asset at once.
- Cross-service steps are not atomic. Order them as: save locally first, then call the other service; if that fails, throw so the local transaction rolls back. Keep a "compensating" action for the rare case (document it; no sagas).

### 6.10 Seed data loading from existing JSON
Option A (recommended, simple and repeatable): a `DataSeeder implements CommandLineRunner` per service, active only in `@Profile("dev")`. It reads `classpath:seed/hospitals.json` etc. (copy the needed `data/*.json` files into each service's `src/main/resources/seed/`), maps them with Jackson into small `*SeedDto` classes (with `@JsonProperty("hospital_id")` for the snake_case files), converts the old status strings to enums (`"Certified Clean"` -> `CERTIFIED_CLEAN`, `"Available"` -> `AVAILABLE`), and saves only if the table is empty (`if (repo.count() == 0)`).
Option B: hand-written `V2__seed_*.sql` Flyway migrations. They are deterministic, but must be regenerated whenever the JSON changes.
Special handling:
- Passwords: seed users get `passwordEncoder.encode(app.seed.demo-password)`, with the value from `application-dev.yml`, never hard-coded and never in prod.
- `'CENTRAL'` source becomes NULL.
- Rental catalog `EQ001...` needs a matching `equipment_asset` row to link (R1). Either create RENTAL_POOL assets for them in the seed, or leave `asset_id` NULL for now.
- `renter-profile.json` becomes one row for `EXT-DEMO-01` (verify the mapping with the PO).
- Use the **`data/*.json`** files as the source. `shared/seed-data.js` is an identical JS copy for `file://` use and is not needed by the backend.

### 6.11 No hard-coding: what to move into config / enums
`application.yml` (`app.*` via `@ConfigurationProperties`):
- `app.calibration-warning-days` (or read from org settings)
- `app.request.default-required-by-days: 3`
- `app.allocation.default-eta-days: 2`
- `app.asset.max-batch-size: 100`, `app.asset.default-warranty-days: 1095`
- `app.asset.default-maintenance-interval-days: 90`, `default-calibration-interval-days: 180`
- `app.rental.default-sanitization-interval-days: 14`, `default-maintenance-interval-days: 90`
- `app.otp.length: 6`, `app.otp.max-attempts: 5`
- `app.currency: INR`, `app.sanitization.default-protocol`
- `app.logistics.default-vehicle` (today `MedVan-03` is hard-coded in `core.js:990`)
- `app.scheduler.auto-return-cron: "0 0 1 * * *"`, `app.scheduler.auto-maintenance-cron`
- `app.jwt.secret: ${JWT_SECRET}`, `app.jwt.expiration-minutes`, `app.cors.allowed-origins`, datasource URL/user/password via env vars

Enums: every status listed in section 1. Constants classes: `RoleCodes`, `IdPrefixes` (`EQ-`, `REQ-`, `ALLOC-`, `TRF-`, `MNT-`, `CAL-`, `INSP-`, `SAN-`, `RR`, `RH`, `RET`, `LR`, `D`, `REC-`), `NotificationTitles` (optional).
Hard-coded values in the prototype to remove: `'HOSP-001'` fallback hospital (`rental-ui.js:213,420,808`...), `'EXT-DEMO-01'` fallback renter (`rental-ui.js:343,440`...), names `'Meenakshi Joshi'`/`'Suresh Verma'` used as fallback signatories (`rental-ui.js:156,1068,1319`), transport cost `160` (`logistics-team/transfer-orders.js:37`, `in-transit.js:31`), checklist scores `'100%'/'58%'` (`core.js:1114`), `distanceFromCentralKm: 20` (`group-admin/hospitals.js:44`), year `2026` baked into ids (`EXP-2026-`, `ALLOC-2026-`, `CNT-2026-`, `MNT-2026-`, `SAN-2026-`; use the current year).

### 6.12 Running locally
`docker-compose.yml` (optional; a local Postgres install also works):
```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: equipcare
      POSTGRES_USER: ${DB_ADMIN_USER:-equipcare}
      POSTGRES_PASSWORD: ${DB_ADMIN_PASSWORD}
    ports: ["5432:5432"]
    volumes:
      - pgdata:/var/lib/postgresql/data
      - ./db/init:/docker-entrypoint-initdb.d
volumes: { pgdata: {} }
```
`db/init/01-schemas.sql`: `CREATE SCHEMA auth; CREATE SCHEMA org; ...` (Flyway can also create its schema via `spring.flyway.create-schemas=true`).
Run order: Postgres -> (eureka) -> auth -> org -> inventory -> maintenance -> logistics -> rental -> notification -> gateway -> React (`npm run dev`). Use IntelliJ "Compound" run configs, or `mvn -pl inventory-service spring-boot:run`.
Sample service `application.yml`:
```yaml
server.port: 8083
spring:
  application.name: inventory-service
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/equipcare}
    username: ${INVENTORY_DB_USER:inventory_user}
    password: ${INVENTORY_DB_PASSWORD}
  jpa:
    hibernate.ddl-auto: validate          # Flyway owns the schema, never "update"
    properties.hibernate.default_schema: inventory
    open-in-view: false
  flyway:
    schemas: inventory
    default-schema: inventory
services:
  org.url: ${ORG_SERVICE_URL:http://localhost:8082}
  notification.url: ${NOTIFICATION_SERVICE_URL:http://localhost:8087}
```

### 6.13 Testing (lightweight)
- Unit test the pure rules first, with no Spring needed: `ReadinessService.recomputeOperationalStatus`, `EligibilityService.check`, `ReserveService.evaluate`, rental cost calculation. These are the parts most likely to break.
- `@DataJpaTest` against Testcontainers Postgres (optional) or H2 in PostgreSQL mode.
- Postman / Swagger collections per workflow (submit request -> allocate -> dispatch -> deliver -> receipt).

---

## 7. Risks and questions for the product owner

| # | Risk / gap (evidence) | Recommendation / question |
|---|---|---|
| R1 | **Two separate equipment registries.** `rental-catalog` (EQ001..EQ008) has no link to `equipment-assets` (which have RENTAL_POOL units). The same physical device could be both "rented" and "allocated internally". | Q: Should every rental catalog item be a RENTAL_POOL asset? Proposal: yes. `catalog_item.asset_id` is UNIQUE and required, and reclassifying an asset into or out of RENTAL_POOL creates or deactivates the catalog item. The UI label "Future Rental (Disabled)" (`core.js:444`) conflicts with the active rental marketplace, so confirm. |
| R2 | Two maintenance systems (`maintenance-records` vs `rental-maintenance`) and two sanitization stores with different status vocabularies. | Proposal: unify them in maintenance-service with a `source` column. Q: Is the rental catalog `condition` scale (Good/Fair/Bad) the same as the asset scale (EXCELLENT/GOOD/NEEDS_REPAIR/DAMAGED)? |
| R3 | No real security: SHA-256 without a salt, a demo passphrase, client-side role checks, no role check at all in `performSanitization` / `performMaintenanceCertification`. | BCrypt + JWT + server-side `@PreAuthorize` everywhere. Remove `demoPassphraseHint` from settings. |
| R4 | `nextId()` = max+1, random contract ids (`CNT-2026-<rand>`), random maintenance certs (`MNT-2026-<rand>`), certificate number = count+1. All can collide under concurrency. | DB sequences. Unique constraints on certificate numbers and contract ids. |
| R5 | Notification `read` flag is global; renter-targeted notifications go to all renters; `renter-profile` is a single shared object. | Per-user read table; `targetUserId` for renter messages; one profile row per renter. |
| R6 | `requestItems` is an array, but only `[0]` is ever used (`core.js:637,876,941`). | Q: Do hospitals need multi-item requests? If not, flatten (recommended). |
| R7 | Rental extension is applied instantly with no hospital approval, no check that the next booking does not clash, and the rental-request row is also mutated (`rental-extension.html:102`). | Q: Should extensions need Hospital Manager approval? Should we prevent double booking by date (today a unit is simply RESERVED/RENTED, so only one booking at a time exists)? |
| R8 | `settlements` and the creation of `logistics-support` tickets have no UI flow. Expenses are recorded but never shown as charges to hospitals. | Q: What is a settlement (inter-hospital cost recovery per `costAllocationPolicy=TRANSPORT_ONLY_SHARED`?). Who raises support tickets? Defer both to a later phase if they are out of scope. |
| R9 | Two kinds of logistics people: `delivery-personnel` (drivers, not users, matched by name) vs `logisticsEmployeeId` (users) on transfers. | Q: Are drivers system users? Proposal: drivers stay a master-data table and are assigned by id; logistics coordinators are users. |
| R10 | `minRentalPeriod` and `securityDeposit` are displayed but never enforced or charged. There are no payments at all. Rental cost = days x dailyRate, where duration = `round((end-start)/day)` with a minimum of 1 (same-day start/end counts as 1 day; a 1-to-3 range counts as 2 days, so confirm whether this is inclusive). | Q: Is the date range inclusive? Should min period and deposit be enforced? Is a payment integration in scope? (Assume no.) |
| R11 | Renter KYC is auto-"Verified" on signup (`core.js:352`). | Q: Is there an admin KYC approval step? |
| R12 | OTP is visible to the logistics user, who also verifies it, so it proves nothing. Stage can be manually set to "Delivered" without the OTP (`track-otp.html:113`). | Show the OTP only to the receiving party (renter on delivery; hospital manager on return). Store a hash, limit attempts, and only allow DELIVERED via verify-otp. |
| R13 | Auto-return and auto-scheduler run in the browser on page load (`rental-ui.js:1550`). | Move them to `@Scheduled` jobs (daily cron from config). Drop `syncMissingReturnPickups` (a data-repair hack). |
| R14 | Status recompute logic is duplicated (`core.js:1130-1137` and `1160-1166`) and slightly different (sanitization step missing in one). A non-clean sanitization maps to `INSPECTION_PENDING` (odd). | Implement it once. Q: Add a dedicated `SANITIZATION_PENDING` operational status? (Recommended for clarity.) |
| R15 | Hospital Mgr role check uses `assertRole` in some places and `assertPermission` in others; roles are editable by the admin, but code paths are hard-wired to role ids. | Decide: secure by role (simple) and treat permissions as informational, or fully permission-based. Recommend role-based for beginners. |
| R16 | Audit gaps: no audit for rental flows or admin CRUD; `entityId` sometimes holds a comma-joined list. | Audit every state-changing endpoint; one row per entity, or keep a VARCHAR(300) list. |
| R17 | Inactive hospital: assets still sit there and requests are blocked, but rentals for catalog items at an inactive hospital are not blocked. | Q: Should deactivating a hospital hide its catalog items? |
| R18 | `autoReturnOnTransfer` setting exists but is unused (always false). Transfers move custody permanently. | Q: Should shared equipment auto-return to the source after a period? If yes, it needs a new "return transfer" workflow. |
| R19 | Distributed consistency: e.g. a return confirmation in rental creates tickets in maintenance; if maintenance is down, they are only half done. | Accept for training. Order calls carefully and surface errors. Optionally an outbox table later. |
| R20 | Timezone: dates use UTC `toISOString().slice(0,10)`, so the "today" date in India can be off by one day before 05:30 IST. | Store TIMESTAMPTZ. Compute business dates with `ZoneId` from config (`app.timezone: Asia/Kolkata`). |
| R21 | Scope creep risk for a beginner team: 33 entities, 7 roles, 2 complex workflows. | Deliver in phases. **Phase 1:** auth + org + gateway + React login/admin pages. **Phase 2:** inventory (catalogue, assets, requests, allocation, transfers) + notifications. **Phase 3:** maintenance and sanitization. **Phase 4:** rental + logistics. **Phase 5:** schedulers, reports, settlements. |

---

## 8. Quick reference: entity to service map

| JSON file | Table | Service/schema |
|---|---|---|
| hospitals.json | org.hospital | org |
| roles.json | org.role + role_permission | org |
| settings.json | org.system_setting | org |
| employees.json | auth.app_user | auth |
| renter-profile.json | auth.renter_profile | auth |
| equipment-categories.json | inventory.equipment_category | inventory |
| equipment-models.json | inventory.equipment_model | inventory |
| equipment-assets.json | inventory.equipment_asset | inventory |
| hospital-reserves.json | inventory.hospital_reserve | inventory |
| equipment-requests.json | inventory.equipment_request | inventory |
| allocations.json | inventory.allocation + allocation_item | inventory |
| transfers.json | inventory.transfer | inventory |
| asset-history.json | inventory.asset_history | inventory |
| expenses.json | inventory.expense | inventory |
| settlements.json | inventory.settlement | inventory (TBD) |
| maintenance-records.json | maintenance.maintenance_record | maintenance |
| calibration-records.json | maintenance.calibration_record | maintenance |
| inspection-records.json | maintenance.inspection_record | maintenance |
| rental-maintenance.json | maintenance.maintenance_ticket | maintenance |
| sanitization-records.json | maintenance.sanitization_record | maintenance |
| sanitization-requests.json | maintenance.sanitization_request | maintenance |
| delivery-personnel.json | logistics.delivery_personnel | logistics |
| logistics-requests.json | logistics.logistics_request | logistics |
| logistics-deliveries.json | logistics.delivery | logistics |
| logistics-support.json | logistics.support_ticket | logistics |
| rental-catalog.json | rental.catalog_item | rental |
| renter-cart.json | rental.cart_item | rental |
| rental-requests.json | rental.rental_request | rental |
| rental-history.json | rental.rental + rental_extension | rental |
| return-requests.json | rental.return_request | rental |
| recall-requests.json | rental.recall_request | rental |
| notifications.json | notify.notification + notification_read | notification |
| audit-logs.json | notify.audit_log | notification |
