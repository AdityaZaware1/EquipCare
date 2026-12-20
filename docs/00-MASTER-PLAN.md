# EquipCare — Master Plan

> Read this file first. It explains **what** we are building, **in what order**, and **why**.
> The detailed analyses are in `01-frontend-analysis.md` and `02-backend-database-analysis.md`.

---

## 1. Where the project is today

| Item | Status today | What the target needs |
|---|---|---|
| Frontend | 55 screens, all built. Plain **HTML + CSS + vanilla JavaScript**, not React | Rebuild the same screens in **React**, keeping the same look (reuse the existing CSS) |
| Data | Saved in the **browser's localStorage**, seeded from `shared/seed-data.js` | Store it in **PostgreSQL** |
| Business logic | Inside the browser (`shared/core.js`, `shared/rental-ui.js`, about 2,000 lines) | Move it into **Spring Boot microservices** |
| Backend | **None** | Spring Boot microservices |
| Security | Fake. Passwords are checked in the browser | JWT login, BCrypt passwords, role checks on the server |

**In simple words:** the existing frontend is a very good **working prototype / design**.
We keep it unchanged in `EquipCare_Updated/` as our **reference**, and build the real application next to it.

---

## 2. Tech stack (fixed, do not change)

| Layer | Technology | Not allowed |
|---|---|---|
| Frontend | React 19 + Vite, JavaScript (not TypeScript), react-router-dom, axios | Tailwind, Bootstrap, Material UI, any UI library, Redux |
| Styling | **Plain CSS** (reuse `shared/base.css`) | CSS frameworks, CSS-in-JS |
| Backend | Java 21, Spring Boot 3, Spring Data JPA, Spring Security + JWT, OpenFeign, Spring Cloud Gateway, Eureka (added in Phase 8) | Kafka, RabbitMQ and Config Server (maybe later as learning extras) |
| Database | PostgreSQL 16 (installed on Windows, no Docker), Flyway for table creation | Hibernate `ddl-auto=update` in real use |
| Build | Maven (backend), npm (frontend) | |

Tools already on this machine: Java 21, Maven 3.9, Node 24, npm 10, Git. **PostgreSQL 16 must be installed on Windows** (the installer also gives pgAdmin). We do not use Docker.

---

## 3. Final folder structure

```
Equipcare Sathwik version 4.0_1/
├── CLAUDE.md                  ← rules and guide for anyone (human or AI) working here
├── docs/                      ← plans and analysis (this file)
├── EquipCare_Updated/         ← OLD prototype. Reference only. DO NOT EDIT.
├── equipcare-backend/         ← NEW Spring Boot microservices (Maven multi-module)
│   ├── pom.xml                (parent)
│   ├── common-lib/            (shared error classes, JWT helper, role constants)
│   ├── api-gateway/           port 8080
│   ├── auth-service/          port 8081
│   ├── org-service/           port 8082
│   ├── inventory-service/     port 8083
│   ├── maintenance-service/   port 8084
│   ├── logistics-service/     port 8085
│   ├── rental-service/        port 8086
│   └── db/setup/              (SQL to create the database + schemas, run once by hand)
└── equipcare-frontend/        ← NEW React app (Vite), port 5173
```

---

## 4. Microservices (decided)

We use **6 business services + 1 gateway**. That is enough to learn microservices properly without being overwhelming.

| Service | Port | DB schema | What it owns | Roles that use it most |
|---|---|---|---|---|
| api-gateway | 8080 | — | One entry URL for React, CORS, routing | everyone |
| auth-service | 8081 | `auth` | users (employees + renters), renter profile, login, register, JWT | all |
| org-service | 8082 | `org` | hospitals, roles, settings/policies, **notifications, audit logs** | Group Admin |
| inventory-service | 8083 | `inventory` | categories, models, assets, reserves, equipment requests, allocations, **transfers**, asset history, expenses | Inventory Mgr, Hospital Mgr, Logistics |
| maintenance-service | 8084 | `maintenance` | maintenance, calibration, inspection, **sanitization** | Maintenance, Sanitization |
| logistics-service | 8085 | `logistics` | rental delivery / pickup jobs, OTP, drivers, support tickets | Logistics |
| rental-service | 8086 | `rental` | rental catalog, cart, rental requests, rentals, extensions, returns, recalls | External Renter, Hospital Mgr |

**Manager decisions (changes from the analyst's draft):**
1. Notifications + audit go **inside org-service** instead of a separate 7th service. One less thing to run.
2. **No Config Server.** (Eureka was added later in Phase 8 on the owner's request: services find each other by name through `eureka-server` on port 8761.)
3. **One PostgreSQL database `equipcare`, one schema per service.** No cross-schema foreign keys. Services store only the other service's ID (for example `hospital_id`).
4. **Internal transfers stay in inventory-service.** They change asset status in the same transaction.
5. Services talk to each other with **OpenFeign (REST)**. No message queues.
6. **Rental catalog is linked to real equipment (owner approved, 2026-12-18).** Each `rental.catalog_item` has a required, unique `asset_id` pointing to an `inventory.equipment_asset` whose pool type is `RENTAL_POOL`. When an item is rented, rental-service tells inventory-service to mark the asset as rented, so it can never be allocated internally at the same time.

---

## 5. The phases (we do ONE phase at a time)

Each phase ends with something you can **run and demo**. We do not start the next phase until the current one works.

### Phase 0 — Setup (foundation)
- Create `equipcare-backend/` parent Maven project + `common-lib`.
- Install PostgreSQL 16 on Windows; run `db/setup/01-create-database.sql` and `02-create-schemas.sql` once to create the `equipcare` database and its 6 schemas.
- Create `equipcare-frontend/` with Vite + React. Copy `base.css`, build the layout: `AppLayout`, `Sidebar`, `Header`, plus `DataTable`, `Modal`, `StatusBadge`, `StatCard`.
- **Done when:** the `equipcare` database with 6 schemas exists in PostgreSQL, and the React app shows an empty dashboard layout with the sidebar.

### Phase 1 — Login + Group Admin
- auth-service: register, login (JWT), BCrypt passwords, seed users from `data/employees.json`.
- org-service: hospitals, roles, settings, audit logs, notifications.
- api-gateway: routes + CORS.
- React: Landing, Sign In, Sign Up, `AuthContext`, `ProtectedRoute`, and all 6 Group Admin pages.
- **Done when:** you log in as the admin and can add/edit hospitals, roles and employees, and the data is saved in Postgres.

### Phase 2 — Inventory master data
- inventory-service: categories, models, assets, hospital reserves, asset history.
- React: Inventory Manager — Dashboard, Equipment Inventory, Add Equipment, Categories & Models. Hospital Manager — Inventory, Reserves.
- **Done when:** the inventory manager can register equipment and see it listed.

### Phase 3 — Internal sharing workflow (main business flow)
- Request → review & match → allocation → transfer → dispatch → in transit → receive.
- React: Hospital Mgr Requests + Deliveries, Inventory Mgr Requests/Allocations/Transfers, Logistics Transfer Orders + In-Transit + Dashboard.
- **Done when:** one equipment request can go from "raised" to "received" across 3 roles.

### Phase 4 — Maintenance & Sanitization (safety lifecycle)
- maintenance-service: maintenance queue, calibration, inspections, sanitization, certificates.
- Readiness logic (`recomputeOperationalStatus`) built **once** inside inventory-service.
- React: all Maintenance Team and Sanitization Team pages, Inventory Mgr Readiness.

### Phase 5 — Rental marketplace (renter side)
- rental-service: catalog, cart, rental requests.
- React: External Renter catalog, details, cart/profile, my requests, request details; Hospital Mgr Rental Requests.

### Phase 6 — Rental operations
- logistics-service: delivery/pickup jobs with **real OTP** (only the receiver sees it).
- Active rentals, extension (with approval), return, recall, post-return maintenance + sanitization.
- React: the remaining Logistics, Renter and Hospital Mgr rental pages.

### Phase 7 — Polish
- Scheduled jobs (auto-return, calibration reminders) with `@Scheduled`.
- Reports pages, support tickets, dashboards with real numbers, final bug list.

Rough effort: frontend ≈ 35–40 days, backend ≈ similar. Done in phases, with you running and checking each one.

---

## 6. Bugs in the prototype we will NOT copy

Found by the analysts (details in the analysis docs):
1. The OTP is shown to the same logistics person who verifies it, and a delivery can be marked "Delivered" without it.
2. Rental extensions apply instantly, with no hospital approval.
3. The cart is not cleared after a rental request.
4. IDs are generated as `max + 1` or randomly, so they can collide. **Fix:** the database generates IDs.
5. Only one renter profile exists, shared by all renters.
6. Notification "read" is shared by all users; some notification links point to pages the role does not have.
7. Some actions have no role check. **Fix:** every endpoint is protected on the server.
8. Hard-coded values (`HOSP-001`, the year `2026` inside IDs) → move to config.
9. Two status styles (`AVAILABLE` vs `"Active Rental"`) → one Java `enum` style everywhere (`ACTIVE_RENTAL`).
10. Background jobs that run on browser page load → `@Scheduled` jobs on the server.

---

## 7. Open questions for the project owner (you)

See the end of the chat / CLAUDE.md "Decisions log". Answers will be recorded there.
