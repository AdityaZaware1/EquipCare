# Phase 7 — API Contract (Polish: scheduled jobs, reports, support tickets, final bug list)

> Additions to **common-lib**, **inventory-service**, **maintenance-service**, **rental-service**, **logistics-service**
> and **org-service**. General rules: `phase-1-api-contract.md` §0. Earlier contracts: phases 4–6.
> Prototype pages to copy the look from: `EquipCare_Updated/hospital-manager/reports.html`,
> `logistics-team/reports.html`, `logistics-team/support-tickets.html`, and `shared/rental-ui.js` `runAutoScheduler` (~1386).
> Do NOT copy prototype bug #10 (jobs that run on browser page load) or its fake chart numbers
> (the "Monthly Deliveries Trend" bars are hard-coded in the prototype; ours come from the database).

## 0. Big design decisions

1. **Background jobs are `@Scheduled` methods on the server** (`@EnableScheduling` in each service that has jobs).
   Every job:
   - has its cron and an `enabled` flag in `application.yml` (`app.scheduler.<job>.cron`, `app.scheduler.<job>.enabled`),
   - reads "today" from the shared `Clock` bean (common-lib `TimeConfig`), so tests can fix the date,
   - is **safe to run twice** (idempotent): it never creates a second ticket, reminder or return for the same thing,
   - writes one row to its service's `scheduler_run` table (see §1) with a short summary,
   - can be started by hand by the Group Admin (`POST .../scheduler/run`), for demos and testing.
2. **System token for jobs.** A job has no logged-in user, so there is no JWT to forward over Feign.
   common-lib gets `SystemTokenProvider`: it creates a short-lived JWT (config `app.system-token.expiration-minutes`, 5)
   for a fixed system user: userId `SYSTEM-SCHEDULER`, role `ROLE-SYSTEM`, fullName `EquipCare Scheduler`, no hospital.
   `AuthHeaderForwardingInterceptor` uses it when there is **no incoming HTTP request** (it already returns early there).
   - `RoleConstants.SYSTEM = "ROLE-SYSTEM"` and `IS_SYSTEM`. It is **not** in `BUILT_IN_ROLES`, there is no user row
     and no role row for it, so nobody can log in with it. Only services (which hold the JWT secret) can create it.
   - Only the endpoints that a job calls allow `ROLE-SYSTEM` (listed in each section). org-service notifications
     and audit-log create must accept it (notifications are already `IS_LOGGED_IN`; check audit create too).
3. **Sanitization is NOT auto-scheduled.** In our system a device is sanitized after every use and every return
   (Phases 4 and 6), so the prototype's "every 14 days" cycle is not needed. Only maintenance and calibration are scheduled.
4. **Reports are computed on the server** and returned as ready numbers. React only draws them (CSS bars, no chart library)
   and builds the CSV file from rows the server returns.
5. **Support tickets live in logistics-service** (plan §4). Raised by Logistics staff, by renters (about their own
   delivery or pickup) and by the overdue-delivery job. Resolved by Logistics.

## 1. Shared table: `scheduler_run` (one per service that has jobs: inventory, rental, logistics)

`scheduler_run`: run_id PK (`RUN-000001`), job_name (enum value), trigger_type (`SCHEDULED`, `MANUAL`),
started_at, finished_at, status (`SUCCESS`, `FAILED`), items_checked INT, items_changed INT, summary VARCHAR(500),
triggered_by (user id or `SYSTEM-SCHEDULER`).

Endpoints (same shape in each of the three services):

| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/api/<svc>/scheduler/runs?limit=10` | ADMIN | → `SchedulerRunResponse[]` newest first |
| POST | `/api/<svc>/scheduler/run` | ADMIN | `{ jobName }` → `SchedulerRunResponse` (runs the job now, trigger MANUAL). 400 for an unknown job name. |
| GET | `/api/<svc>/scheduler/jobs` | ADMIN | → `[{ jobName, label, cron, enabled, lastRun }]` |

`SchedulerRunResponse`: `{ runId, jobName, jobLabel, triggerType, startedAt, finishedAt, status, itemsChecked, itemsChanged, summary, triggeredBy }`.
A failed job: status `FAILED`, the exception message (no stack trace) in `summary`, logged at ERROR. Never swallowed silently.

## 2. Jobs

### 2.1 inventory-service — `ASSET_SCHEDULE_CHECK` (daily, default `0 0 1 * * *`)
For every active asset:
- **Calibration** (only `calibration_required`):
  - `next_calibration_date` before today → `calibration_status = EXPIRED`;
  - within the warning days (org setting `calibration_warning_days`, fallback `app.calibration-warning-days`) → `DUE_SOON`;
  - otherwise leave it as it is.
  When the status changes, call `AssetReadinessService.recomputeOperationalStatus` (the one status rule) and record
  an asset-history event. Notify the Maintenance team (central role, no targetHospitalId) **only when the status changed**,
  so there is no daily spam.
- **Preventive maintenance** (only `maintenance_required`): `next_maintenance_date` on or before today → collect it.
- **Expired calibration** → collect it as a calibration job.
- Send all collected items in ONE call to maintenance-service `POST /api/maintenance/internal/auto-tickets` (§3).
  If that call fails, the job is FAILED (status changes already saved stay saved; the next run tries the tickets again).

### 2.2 rental-service — `RENTAL_DUE_CHECK` (daily, default `0 0 2 * * *`)
- **Reminder**: rental `ACTIVE`, `end_date = today + app.rental.due-reminder-days` (config, 1), `due_reminder_sent_at` empty
  → notify the renter ("Your rental RNT-… ends on …; extend or request a return") and set `due_reminder_sent_at`.
- **Auto-return**: rental `ACTIVE`, `end_date + app.rental.auto-return-grace-days` (config, 1) before today, no active return:
  - if an extension is `PENDING` → do not return; notify the owning HM once ("decide on extension EXT-… for an overdue rental"),
    remember it with `overdue_alert_sent_at`;
  - else start a return with the **existing** return logic (`ReturnStarter`): type `AUTO_DUE_DATE`, pickup = rental delivery address,
    preferred date = today, reason "Rental period ended on <end date>", logistics job priority `HIGH`.
    Notify renter and HM. Audit action by `SYSTEM-SCHEDULER`.
- Callees that must accept `ROLE-SYSTEM` for this job: logistics create-job endpoint, inventory rental-status endpoint
  (if the return start calls it), org notifications and audit.

### 2.3 logistics-service — `OVERDUE_DELIVERY_CHECK` (hourly, default `0 0 * * * *`)
- Delivery not `DELIVERED`, `expected_arrival_at` more than `app.logistics.overdue-alert-hours` (config, 4) ago, and no
  support ticket from the system for it yet → create a support ticket (§4): source `SYSTEM`, category `DELAY`,
  priority `HIGH`, subject "Delivery DLV-… is overdue". Notify the Logistics team.

## 3. maintenance-service addition

| Method | Path | Who | Body → Response |
|---|---|---|---|
| POST | `/api/maintenance/internal/auto-tickets` | SYSTEM, ADMIN, INV | `{ items: [{ assetId, hospitalId, jobKind (PREVENTIVE_MAINTENANCE / CALIBRATION), dueDate, reason }] }` → `{ createdTicketIds: [], skipped: [{ assetId, reason }] }` |

- Creates tickets with the existing ticket logic, source `AUTO_SCHEDULER` (already in `TicketSource`), raised by `SYSTEM-SCHEDULER`.
  `PREVENTIVE_MAINTENANCE` → `MaintenanceType.PREVENTIVE`. `CALIBRATION` → a calibration job in the existing calibration
  flow if one exists for this asset type of work; otherwise a `PREVENTIVE` ticket whose issue text says "Calibration expired".
  (The backend developer picks whichever fits the Phase 4 code and writes the choice in the deviations list.)
- **Skips** an asset that already has an open ticket (any status that is not completed/closed) — that is what makes the job idempotent.
- Notifies the Maintenance team once per call with the number of new tickets (not one notification per ticket).

## 4. Support tickets (logistics-service)

### 4.1 Enums
`SupportCategory`: `OTP_ISSUE`, `DELAY`, `DAMAGE`, `ADDRESS_ISSUE`, `OTHER`.
`SupportPriority`: `URGENT`, `HIGH`, `NORMAL`, `LOW`.
`SupportStatus`: `OPEN`, `IN_PROGRESS`, `RESOLVED`.
`SupportSource`: `LOGISTICS`, `RENTER`, `SYSTEM`.

### 4.2 Table `support_ticket`
ticket_id PK (`ST-000001`), delivery_id NULL, job_id NULL, rental_id NULL, equipment_name (snapshot) NULL, hospital_id NULL,
renter_id NULL, category, priority, status, source, subject (max 150), description (max 1000),
raised_by_user_id, raised_by_name, assigned_to_user_id NULL, assigned_to_name NULL, resolution_notes NULL,
resolved_by NULL, resolved_at NULL, created_at, updated_at.
Seed: 3 demo tickets (one OPEN OTP_ISSUE from the renter on DLV-000002 or another seeded delivery, one IN_PROGRESS DELAY,
one RESOLVED DAMAGE) using existing seeded deliveries.

### 4.3 Endpoints (`/api/logistics`)

| Method | Path | Who | Body → Response |
|---|---|---|---|
| GET | `/support-tickets?status=&priority=&category=` | LOG, ADMIN: all. EXT: own only | → `SupportTicketResponse[]` newest first |
| GET | `/support-tickets/{ticketId}` | same rule | → `SupportTicketResponse` (403 if not allowed) |
| GET | `/support-tickets/summary` | LOG, ADMIN | → `{ open, inProgress, resolved, urgentOpen }` |
| POST | `/support-tickets` | LOG, EXT | `{ deliveryId?, rentalId?, category, priority, subject, description }` → 201. At least one of deliveryId / rentalId for EXT. EXT must be the renter of that delivery/rental (look up the job's `renter_id`), else 403. Server fills job, rental, equipment, hospital, renter, raiser, source. EXT may not choose `URGENT` (400). Notify the Logistics team when an EXT raises one. |
| POST | `/support-tickets/{ticketId}/start` | LOG | `{}` → status `IN_PROGRESS`, assigned to the caller. Only from `OPEN`. |
| POST | `/support-tickets/{ticketId}/resolve` | LOG | `{ resolutionNotes }` (required, max 1000) → `RESOLVED`. From `OPEN` or `IN_PROGRESS`. Notify the renter (targetUserId) when the ticket has a renter. |

`SupportTicketResponse`: all columns above + `categoryLabel`, `priorityLabel`, `statusLabel`, `sourceLabel`, `canStart`, `canResolve`
(booleans for the caller). **Never** include OTP values or hashes, even for OTP_ISSUE tickets.

## 5. Reports

### 5.1 Logistics reports (logistics-service, LOG and ADMIN)
`GET /api/logistics/reports/summary?months=6` (months 1–12, default 6) →
```
{ completionRate, activeInTransit, completedHandovers, pendingAssignment,
  averageDeliveryHours, otpFirstTrySuccessRate, openSupportTickets,
  monthlyTrend: [{ month: "2026-07", label: "Jul", deliveries, returnPickups }],
  stageDistribution: [{ stage, label, count, percent }],
  driverPerformance: [{ personnelId, fullName, completed, active }] }
```
- completionRate = delivered / all deliveries (integer percent, 0 when none). averageDeliveryHours = dispatched → delivered, 1 decimal.
- otpFirstTrySuccessRate = delivered deliveries with 0 failed OTP attempts / delivered.
- monthlyTrend: one entry per month for the last N months **including empty months** (count 0), by `delivered_at`.

`GET /api/logistics/reports/deliveries` → rows for CSV:
`[{ deliveryId, jobId, jobTypeLabel, equipmentName, driverName, vehicleNumber, stageLabel, otpVerified, dispatchedAt, deliveredAt }]`.

### 5.2 Hospital branch report (rental-service)
`GET /api/rental/reports/hospital?hospitalId=` — HM: own hospital (param ignored); INV and ADMIN: hospitalId required →
```
{ hospitalId, hospitalName,
  rentalRevenue, earnedRevenue, openRevenue,
  utilizationRate, catalogAssets, activeRentals, completedRentals,
  approvedRequests, rejectedRequests, pendingRequests,
  extensionsApproved, recalls, averageRentalDays,
  statusBreakdown: [{ status, label, count, percent }],
  categoryDistribution: [{ category, count, percent }],
  monthlyRevenue: [{ month, label, revenue, rentals }],
  topEquipment: [{ catalogItemId, name, rentals, revenue }] }
```
- rentalRevenue = sum of `total_cost` of all rentals of the hospital (they exist only after approval);
  earnedRevenue = rentals `RETURNED`; openRevenue = the rest.
- utilizationRate = catalog items whose status is not `AVAILABLE` / all catalog items (integer percent).
- monthlyRevenue: last 6 months by rental start date, including empty months. topEquipment: top 5 by revenue.

`GET /api/rental/reports/hospital/catalog-rows?hospitalId=` → rows for CSV:
`[{ catalogItemId, assetId, name, category, manufacturer, statusLabel, location, dailyRate }]`.

## 6. Gateway
No new routes (the `/api/logistics/**`, `/api/rental/**`, `/api/inventory/**`, `/api/maintenance/**` routes already exist).
Check that `/api/<svc>/scheduler/**` and `/api/logistics/support-tickets/**` pass through.

## 7. Final bug list (both developers)
- Backend: every dashboard endpoint returns real numbers from the database (no constants pretending to be data);
  every new endpoint has a role check; new config values in `application.yml`; tests for each job (fixed `Clock`),
  for support-ticket permissions (EXT cannot see another renter's ticket) and for the report numbers.
- Frontend: look through every built page for hard-coded numbers, dead buttons and "Phase 7" notes; fix or remove them.
  Notifications created in this phase must link to pages that the receiving role has.

## 8. Frontend pages in Phase 7

| Page | Path (existing constant) | Role | What it shows |
|---|---|---|---|
| Logistics Reports & Analytics | `LOGISTICS_PATHS.REPORTS` | LOG | Callout + "Export Deliveries CSV"; 4 KPI cards (Completion Rate, Active In-Transit, Completed Handovers, Pending Assignment); second row: Avg delivery hours, OTP first-try success, Open support tickets; Monthly trend (CSS bar columns from `monthlyTrend`, deliveries + returns); Stage distribution (CSS bar rows); Driver performance table. Months selector (3 / 6 / 12). |
| Support Tickets | `LOGISTICS_PATHS.SUPPORT` | LOG | Summary cards; filters (status, priority, category, search); table (Ticket ID, Delivery / Equipment, Subject, Category, Priority, Status, Source, Raised, Action); details drawer; "Start" and "Resolve" (modal, notes required); "New Ticket" modal (pick a delivery from `GET /api/logistics/deliveries`). Sidebar badge not required. |
| Branch Reports | `HOSPITAL_PATHS.REPORTS` | HM | Callout + "Export Catalog CSV"; KPI cards (Rental Revenue, Utilization Rate, Approved Requests, Catalog Assets) + second row (Earned, Open, Active rentals, Avg rental days); Status Breakdown and Category Distribution (CSS bars); Monthly revenue (CSS columns); Top equipment table. |
| Rental Details (existing) | `RENTER_PATHS.RENTAL_DETAILS` | EXT | New "Report a delivery problem" button (modal: category, priority without URGENT, subject, description) and a "Support tickets" section listing this rental's tickets with status and resolution notes. |
| Admin Dashboard (existing) | `ADMIN_PATHS.DASHBOARD` | ADMIN | New "Scheduled Jobs" card: one row per job from the three services (`/scheduler/jobs`): label, schedule, last run (time, status, summary), "Run now" button → shows the result in a toast and refreshes. |

Rules:
- New service files: `src/services/reportService.js`, `src/services/supportTicketService.js`, `src/services/schedulerService.js`
  (or add to existing service files if that reads better); paths in `constants/apiPaths.js`; labels/options in `src/constants/`.
- CSV: one small helper `src/utils/csvExport.js` (escape quotes, commas and new lines; adds a BOM so Excel shows ₹ correctly).
- Bars: plain CSS (`.report-bar-track`, `.report-bar-fill`); the width is dynamic, so an inline `style={{ width }}` is allowed.
- Add the 3 new pages to `BUILT_PAGES` in `App.jsx`. After this phase every sidebar item has a real page.
