# EquipCare — Medical Equipment Sharing & Care Platform

EquipCare helps a group of hospitals **share medical equipment** (ventilators, monitors, wheelchairs, ...).

- Hospitals **request** equipment from a central inventory, and **logistics** staff move it between branches.
- Every device goes through **maintenance, calibration, inspection and sanitization** before it can be used.
- **External renters** (clinics, individuals) can **rent** devices. Deliveries are confirmed with a one-time password (OTP) that only the receiver sees.

Built with **React + plain CSS** on the frontend and **Spring Boot microservices + PostgreSQL** on the backend.

---

## Table of contents

1. [Tech stack](#tech-stack)
2. [Architecture](#architecture)
3. [Project structure](#project-structure)
4. [Prerequisites](#prerequisites)
5. [Setup (first time only)](#setup-first-time-only)
6. [Start the application](#start-the-application)
7. [Demo logins](#demo-logins)
8. [Useful URLs](#useful-urls)
9. [Configuration](#configuration)
10. [Running tests and checks](#running-tests-and-checks)
11. [Troubleshooting](#troubleshooting)
12. [More documentation](#more-documentation)

---

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React 19, Vite 8, JavaScript, react-router-dom 7, axios, **plain CSS** (no Tailwind/Bootstrap) |
| Backend | Java 21, Spring Boot 3.5, Spring Data JPA, Spring Security + JWT, OpenFeign, Spring Cloud Gateway, Eureka |
| Database | PostgreSQL 16, one database `equipcare` with one schema per service, tables created by **Flyway** |
| Build tools | Maven (backend), npm (frontend) |

---

## Architecture

```
                         React app (http://localhost:5173)
                                      │
                                      ▼
                         API Gateway  (http://localhost:8080)
                                      │   routes by service name (lb://...)
                                      ▼
        ┌──────────────┬──────────────┼──────────────┬──────────────┬──────────────┐
        ▼              ▼              ▼              ▼              ▼              ▼
   auth-service   org-service  inventory-service maintenance-  logistics-    rental-service
      :8081          :8082          :8083        service :8084  service :8085     :8086
        │              │              │              │              │              │
        └──────────────┴──────────────┴──────┬───────┴──────────────┴──────────────┘
                                             ▼
                          PostgreSQL :5432  (database "equipcare", 6 schemas)

   eureka-server :8761 — every service and the gateway register here and find each other by name.
```

| Service | Port | What it owns |
|---|---|---|
| `eureka-server` | 8761 | Service registry (the "phone book" of the services) |
| `api-gateway` | 8080 | Single entry point for React, routing and CORS |
| `auth-service` | 8081 | Users (employees + renters), login, sign up, JWT tokens |
| `org-service` | 8082 | Hospitals, roles, policies, notifications, audit logs |
| `inventory-service` | 8083 | Equipment, categories, reserves, requests, allocations, transfers, readiness |
| `maintenance-service` | 8084 | Maintenance tickets, calibration, inspections, sanitization, certificates |
| `logistics-service` | 8085 | Delivery / pickup jobs, drivers, OTP verification, support tickets |
| `rental-service` | 8086 | Rental catalog, cart, requests, rentals, extensions, returns, recalls |

Each service checks the JWT itself. Services call each other with OpenFeign.

### User roles

| Role | Main job |
|---|---|
| Group Admin | Hospitals, roles, employees, policies, audit logs, scheduled jobs |
| Central Inventory Manager | Register equipment, review requests, allocate, track transfers |
| Hospital Manager | Request equipment, receive deliveries, approve rentals, handle returns |
| Maintenance Team | Repairs, calibration, inspections, certificates |
| Sanitization Team | Clean and certify equipment |
| Logistics Team | Transport, deliveries with OTP, support tickets |
| External Renter | Browse catalog, rent, extend, return |

---

## Project structure

```
.
├── equipcare-backend/        Spring Boot microservices (Maven multi-module)
│   ├── common-lib/           shared code: JWT, errors, role and validation constants
│   ├── eureka-server/        service registry
│   ├── api-gateway/
│   ├── auth-service/  org-service/  inventory-service/
│   ├── maintenance-service/  logistics-service/  rental-service/
│   ├── local-db-runner/      dev tool: a temporary PostgreSQL without installing anything
│   └── db/setup/             SQL scripts to create the database and schemas
├── equipcare-frontend/       React app (Vite)
│   └── src/  pages/ components/ services/ constants/ utils/ styles/
├── docs/                     master plan, analysis reports, API contract per phase
├── EquipCare_Updated/        old HTML prototype (design reference, read only)
└── CLAUDE.md                 project guide: coding rules, decisions, progress
```

---

## Prerequisites

| Tool | Version | Check with |
|---|---|---|
| Java JDK | 21 | `java -version` |
| Maven | 3.9+ | `mvn -v` |
| Node.js (with npm) | 20+ (tested with 24) | `node -v` |
| PostgreSQL | 16 (with pgAdmin) | — |
| Git | any | `git --version` |

> **No PostgreSQL yet?** You can still run everything: the `local-db-runner` tool starts a temporary PostgreSQL 16
> for you (see [Option B](#option-b-temporary-database-no-install)).

---

## Setup (first time only)

### 1. Clone the repository

```bash
git clone <your-repository-url>
cd <repository-folder>
```

### 2. Prepare the database

#### Option A: Installed PostgreSQL 16 (recommended)

1. Open **pgAdmin** (or `psql`) and connect as the `postgres` user.
2. Run `equipcare-backend/db/setup/01-create-database.sql`. It creates the database `equipcare`.
3. Connect to the new `equipcare` database and run `equipcare-backend/db/setup/02-create-schemas.sql`. It creates the schemas
   `auth`, `org`, `inventory`, `maintenance`, `logistics`, `rental`.
4. If your PostgreSQL user or password is not `postgres` / `postgres`, set the environment variables
   `DB_USERNAME` and `DB_PASSWORD` (see [Configuration](#configuration)).

You do **not** create any tables by hand. When each service starts, **Flyway** creates its tables and loads the demo data.

#### Option B: Temporary database (no install)

Skip the steps above. You start the temporary database in step 1 of [Start the application](#start-the-application).
Its data lives in `equipcare-backend/local-db-runner/target/` and is deleted by `mvn clean`.

### 3. Build the backend

```bash
cd equipcare-backend
mvn install -DskipTests
```

### 4. Install the frontend packages

```bash
cd equipcare-frontend
npm install
```

The frontend reads the gateway address from `equipcare-frontend/.env`. If the file is missing, copy `.env.example` to `.env`.
The default value is `VITE_API_BASE_URL=http://localhost:8080`.

---

## Start the application

Start each part in its **own terminal**, **in this order**. Wait until a service prints `Started ...Application` before you start the next one.

| # | What | Folder | Command |
|---|---|---|---|
| 1 | Database *(Option B only)* | `equipcare-backend` | `mvn -pl local-db-runner exec:java` |
| 2 | Eureka server | `equipcare-backend` | `mvn -pl eureka-server spring-boot:run` |
| 3 | org-service | `equipcare-backend` | `mvn -pl org-service spring-boot:run` |
| 4 | auth-service | `equipcare-backend` | `mvn -pl auth-service spring-boot:run` |
| 5 | inventory-service | `equipcare-backend` | `mvn -pl inventory-service spring-boot:run` |
| 6 | maintenance-service | `equipcare-backend` | `mvn -pl maintenance-service spring-boot:run` |
| 7 | logistics-service | `equipcare-backend` | `mvn -pl logistics-service spring-boot:run` |
| 8 | rental-service | `equipcare-backend` | `mvn -pl rental-service spring-boot:run` |
| 9 | api-gateway | `equipcare-backend` | `mvn -pl api-gateway spring-boot:run` |
| 10 | Frontend | `equipcare-frontend` | `npm run dev` |

Then open **http://localhost:5173** and sign in with a [demo login](#demo-logins).

**Tips**
- Open http://localhost:8761. When all **7** apps (6 services + gateway) are listed, the backend is ready.
  A service that was just started can take 10–30 seconds before the gateway can reach it.
- **Faster start:** after `mvn install -DskipTests` you can also run the built jars, for example
  `java -jar org-service/target/org-service-1.0.0.jar` (same order).
- **To stop:** press `Ctrl + C` in each terminal. Stop the temporary database (Option B) last.

---

## Demo logins

Sign in with the **user ID or the email**. The demo password is in
[`EquipCare_Updated/CREDENTIALS.txt`](EquipCare_Updated/CREDENTIALS.txt). It is the same for every demo user.

> This is **demo seed data only**. Never use these logins or passwords outside local development.

| Role | User ID | Email |
|---|---|---|
| Group Admin | `EMP-001` | admin@equipcare.org |
| Central Inventory Manager | `EMP-002` | inventory@equipcare.org |
| Hospital Manager (Metro Care General) | `EMP-004` | mcgh.manager@equipcare.org |
| Hospital Manager (St. Jude Surgical) | `EMP-005` | sjstc.manager@equipcare.org |
| Maintenance Team | `EMP-007` | maintenance@equipcare.org |
| Logistics Team | `EMP-009` | logistics@equipcare.org |
| Sanitization Team | `EMP-013` | sanitization@equipcare.org |
| External Renter | `EXT-DEMO-01` | partner@external-demo.org |

New external renters can register themselves on the **Sign Up** page.

---

## Useful URLs

| What | URL |
|---|---|
| Web app | http://localhost:5173 |
| API gateway | http://localhost:8080 |
| Eureka dashboard | http://localhost:8761 |
| Swagger UI (API test pages) | http://localhost:8081/swagger-ui.html (auth). Use the same path on 8082–8086 for the other services |
| Health check | `http://localhost:<port>/actuator/health` |

**Swagger login:** call `POST /api/auth/login`, copy the `token` from the response, click **Authorize** and paste it.

---

## Configuration

Every setting has a local-development default, so **nothing is required to run locally**.
Change them with environment variables:

| Variable | Default | Used by |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/equipcare` | all 6 business services |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / `postgres` | all 6 business services |
| `JWT_SECRET` | a dev-only secret | every service. It **must be the same** in all of them |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | every service and the gateway |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | api-gateway (CORS) |
| `VITE_API_BASE_URL` | `http://localhost:8080` | frontend (`equipcare-frontend/.env`) |

Example (PowerShell, in the same terminal before starting a service):

```powershell
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your-password"
mvn -pl org-service spring-boot:run
```

> For any shared or production environment, set your own `JWT_SECRET` and database password. Never commit real secrets.

Scheduled background jobs: calibration and maintenance check, rental due-date check with auto-return, and overdue delivery
check. Their schedule is set in each service's `application.yml` (`app.scheduler.*`). The Group Admin can also run them
by hand: **Admin Dashboard → Scheduled Jobs → Run now**.

---

## Running tests and checks

```bash
# Backend: build + all tests (tests start their own temporary PostgreSQL, no setup needed)
cd equipcare-backend
mvn install

# Frontend: lint and production build
cd equipcare-frontend
npm run lint
npm run build
```

---

## Troubleshooting

| Problem | Fix |
|---|---|
| `local-db-runner` fails: port 5432 already in use | Another PostgreSQL is running. Use that one (Option A), or stop it while you use the temporary database. |
| `local-db-runner`: "could not lock ... epg-lock" | An old copy is still running. Stop the old Java process and any leftover `postgres.exe`, then start again. |
| `java -jar local-db-runner-1.0.0.jar` says "no main manifest" | Start it with `mvn -pl local-db-runner exec:java`. |
| The gateway returns `503` for a service | The service is not registered in Eureka yet. Check http://localhost:8761 and wait 10–30 seconds. |
| A service fails with "Connection refused" to the database | Start the database first, and check `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`. |
| Login works but every call returns `401` | `JWT_SECRET` differs between services. Use the same value everywhere. |
| The browser shows a CORS error | Open the app at http://localhost:5173, or set `FRONTEND_ORIGIN` on the gateway. |
| Tests fail to start with "not enough memory" | Close heavy apps, or run `MAVEN_OPTS=-Xmx512m mvn install "-DargLine=-Xmx768m"`. |

More problems and fixes are in [`CLAUDE.md`](CLAUDE.md#9-problems--fixes).

---

## More documentation

| File | What it explains |
|---|---|
| [`CLAUDE.md`](CLAUDE.md) | Project guide: coding rules, decisions log, progress, glossary for beginners |
| [`docs/00-MASTER-PLAN.md`](docs/00-MASTER-PLAN.md) | Overall plan, services and phases |
| [`docs/phase-1-api-contract.md`](docs/phase-1-api-contract.md) … [`phase-8`](docs/phase-8-validation-and-eureka.md) | API contract of each phase (endpoints, rules, pages) |
| [`equipcare-backend/README.md`](equipcare-backend/README.md) | Backend details: modules, settings, per-phase notes |
