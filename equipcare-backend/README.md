# EquipCare backend

Spring Boot 3.5 microservices (Java 21, Maven). React talks **only** to the API gateway on port 8080.

## Modules

| Module | What it is | Port | DB schema |
|---|---|---|---|
| `common-lib` | Shared code: error JSON, exceptions, role constants, JWT service + filter, Feign header forwarding | — | — |
| `eureka-server` | **Phase 8:** service registry (Netflix Eureka). Every service and the gateway register here; Feign clients and gateway routes find services by name. Dashboard: http://localhost:8761 | 8761 | — |
| `api-gateway` | Front door. Routes `/api/auth/**`, `/api/org/**`, `/api/inventory/**`, `/api/maintenance/**`, `/api/logistics/**` and `/api/rental/**`, handles CORS | 8080 | — |
| `auth-service` | Users (employees + renters), login, sign up, JWT | 8081 | `auth` |
| `org-service` | Hospitals, roles, platform settings, audit logs, notifications | 8082 | `org` |
| `inventory-service` | Equipment categories, models, assets (register, edit, reclassify, retire, hospital usage), hospital reserves, inventory dashboard; **Phase 3:** equipment requests, allocations, transfers, receipt, logistics dashboard; **Phase 4:** readiness list/summary, readiness updates, expenses | 8083 | `inventory` |
| `maintenance-service` | **Phase 4:** maintenance / calibration / inspection records, maintenance tickets + certificates, sanitization requests + certificates, maintenance and sanitization dashboards | 8084 | `maintenance` |
| `rental-service` | **Phase 5:** rental catalog (linked to RENTAL_POOL assets), renter cart, rental requests (submit / cancel / approve / reject), rentals (read-only), renter + hospital rental dashboards; **Phase 6:** logistics callbacks, extensions, returns, recalls, post-return completion | 8086 | `rental` |
| `logistics-service` | **Phase 6:** rental delivery / return pickup jobs, drivers (delivery personnel), deliveries with a real hashed OTP, logistics rental dashboard | 8085 | `logistics` |
| `local-db-runner` | **Dev tool only**: a temporary PostgreSQL 16 without installing it | 5432 | — |
| `db/setup/` | SQL to create the database + schemas on a real PostgreSQL (run once) | — | — |

Inside each service the packages are always the same:
`controller → service → repository → entity`, plus `dto`, `mapper`, `enums`, `config`, `constants`, `client`.

Tables are created by **Flyway** when a service starts:
- `src/main/resources/db/migration` → table structure (`V1__create_tables.sql`, later `V2__...`).
- `src/main/resources/db/seed` → **demo data** for development (`V1_1__seed_demo_data.sql`).
- inventory-service Phase 3: `V2__create_sharing_tables.sql` (equipment_request, allocation, allocation_item, transfer) and
  `V2_1__seed_sharing_demo_data.sql` (2 open requests: REQ-000001 URGENT from HOSP-002, REQ-000002 HIGH from HOSP-003).

## Build

```bash
cd equipcare-backend
mvn install          # builds everything and runs the tests (tests use their own temporary PostgreSQL)
mvn install -DskipTests   # faster, without tests
```

## Run (9 terminals, in this order: db → eureka → org → auth → inventory → maintenance → logistics → rental → gateway)

```bash
# 1. Database. Skip this if PostgreSQL 16 is installed and db/setup/*.sql was run.
mvn -pl local-db-runner exec:java

# 2. eureka-server (Phase 8) - the "phone book" of the services. Dashboard: http://localhost:8761
mvn -pl eureka-server spring-boot:run

# 3. org-service
mvn -pl org-service spring-boot:run

# 4. auth-service
mvn -pl auth-service spring-boot:run

# 5. inventory-service (needs org-service for hospitals, settings, audit logs and notifications)
mvn -pl inventory-service spring-boot:run

# 6. maintenance-service (needs inventory-service for assets/readiness and org-service for audit + notifications)
mvn -pl maintenance-service spring-boot:run

# 7. logistics-service (needs rental-service for the dispatched/delivered callbacks and org-service for notifications)
mvn -pl logistics-service spring-boot:run

# 8. rental-service (needs inventory, logistics, maintenance and org-service)
mvn -pl rental-service spring-boot:run

# 9. api-gateway
mvn -pl api-gateway spring-boot:run
```

All commands are run from the `equipcare-backend` folder (run `mvn install -DskipTests` once first).
Alternative: `java -jar org-service/target/org-service-1.0.0.jar` (same for every service and the api-gateway).
The local-db-runner is not a runnable jar: always start it with `mvn -pl local-db-runner exec:java`.
Stop a service with **Ctrl + C**.

**Eureka (Phase 8):** each service registers under its `spring.application.name` (`org-service`, `auth-service`, ...).
Feign clients use `@FeignClient(name = "org-service")` and the gateway routes use `lb://org-service`, so no service
URL or port is written in the settings any more. A service started before Eureka does not crash: it keeps running,
retries in the background and registers when Eureka is up. Wait ~10-30 seconds after starting a service before the
gateway can route to it (the gateway refreshes its address list every 5 seconds).
Check the registered services: http://localhost:8761 (dashboard) or `GET http://localhost:8761/eureka/apps`.

## Settings (environment variables)

Every value has a local-development default in `application.yml`, so nothing is required locally.

| Variable | Default | Used by |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/equipcare` | auth, org, inventory, maintenance, logistics, rental |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / `postgres` | auth, org, inventory, maintenance, logistics, rental |
| `JWT_SECRET` | a dev-only secret (must be the same in every service) | every service |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | every service and the gateway (Phase 8) |
| `EUREKA_INSTANCE_HOSTNAME` | `localhost` | every service and the gateway: the host name they register with |
| `EUREKA_PORT` | `8761` | eureka-server |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | gateway (CORS) |

## Swagger UI (try the APIs in the browser)

- auth-service: http://localhost:8081/swagger-ui.html
- org-service: http://localhost:8082/swagger-ui.html
- inventory-service: http://localhost:8083/swagger-ui.html
- maintenance-service: http://localhost:8084/swagger-ui.html
- logistics-service: http://localhost:8085/swagger-ui.html
- rental-service: http://localhost:8086/swagger-ui.html

Log in with `POST /api/auth/login`, copy the `token`, click **Authorize** and paste it.
Health checks: `http://localhost:808x/actuator/health`.

## Demo logins

Login id = email **or** user id. Passwords: see `EquipCare_Updated/CREDENTIALS.txt` (demo data only).

| Role | User id | Email |
|---|---|---|
| Group Admin | `EMP-001` | admin@equipcare.org |
| Inventory Manager | `EMP-002` | inventory@equipcare.org |
| Hospital Manager (MCGH) | `EMP-004` | mcgh.manager@equipcare.org |
| Maintenance | `EMP-007` | maintenance@equipcare.org |
| Sanitization | `EMP-013` | sanitization@equipcare.org |
| Logistics | `EMP-009` | logistics@equipcare.org |
| External Renter | `EXT-DEMO-01` | partner@external-demo.org |
| Inactive (login blocked) | `EMP-011` | inactive.staff@equipcare.org |

inventory-service settings (`app.*` in its application.yml): `currency` (INR), `calibration-warning-days` (14, used only
when org-service settings cannot be read), `registration.max-batch-size` (100), `registration.default-warranty-days` (1095),
default location labels.
Phase 3 adds `request.default-required-days` (3), `request.max-quantity` (20), `transfer.default-eta-days` (2),
`transfer.default-vehicle`, `transfer.receiving-location-suffix` ("Receiving Pool"), `transfer.quarantine-location`
and `transfer.recent-transfer-limit` (5).

## Phase 3 sharing workflow (inventory-service)

Hospital Manager `POST /requests` → Inventory Manager `GET /requests/{id}/eligible-stock` and
`POST /requests/{id}/decision` (ALLOCATE / REJECT / AWAIT_AVAILABILITY) → one allocation + transfer per source →
Logistics `schedule-pickup` → `dispatch` → `deliver` (optional transport cost = expense) → destination Hospital Manager
`receipt` (accept / reject). Each step is one database transaction; audit logs and notifications go to org-service
(a failure there never undoes the step). Business rules: `EligibilityService`, `ReserveHeadroomCalculator`,
`AllocationService`, `TransferService`, `TransferReceiptService`. Tests: `SharingWorkflowIntegrationTest`.

## Phase 4 maintenance & sanitization (maintenance-service + inventory readiness)

- inventory-service owns the asset and THE status rule `AssetReadinessService.recomputeOperationalStatus`
  (also used by registration, receipt, allocation cancel and usage release). New: `GET /readiness?filter=`,
  `GET /readiness/summary`, `POST /assets/{id}/readiness`, `POST /expenses`. Flyway `V3__add_expense_reference.sql`
  and demo `V3_1__seed_readiness_demo_data.sql` (EQ-VNT-000007 = inspection PENDING + calibration EXPIRED, clean).
- maintenance-service saves a record, then calls inventory-service in the same request. If inventory-service fails,
  the record is rolled back and the answer is **503** (`InventoryGateway`). Audit logs / notifications never undo a step.
- "Release for sanitization" in inventory-service opens a `POST_USE` request in maintenance-service; if that service
  is down the usage change still succeeds (warning in the log).
- Settings (`app.*` in maintenance-service): (service URLs: Eureka since Phase 8)
  `sanitization.default-protocol`, `dashboard.recent-certificate-limit` (5). inventory-service adds
  `readiness.default-maintenance-interval-days` (90) / `default-calibration-interval-days` (180).
- Tests: `AssetReadinessServiceTest` (unit), `ReadinessIntegrationTest`, `MaintenanceServiceIntegrationTest`.

## Phase 5 rental marketplace (rental-service + small inventory/auth additions)

- Every catalog item is a real RENTAL_POOL asset (`catalog_item.asset_id` unique). Readiness ("bookable") comes from
  inventory-service: `BookabilityChecker` returns the list of reasons (empty = bookable). Lists call inventory ONCE;
  if it is down they still answer, with `bookable=false` + "Readiness check unavailable".
- Submit (EXT) = one transaction: row lock on the catalog item (`SELECT … FOR UPDATE`, plus `@Version`), date rules
  (`RentalPeriodCalculator`, duration inclusive), live readiness check, catalog RESERVED, inventory `RESERVE`, item
  removed from the cart. If inventory refuses → 400 with its message, if it is down → 503, nothing saved.
- Cancel (EXT, own, PENDING) and reject (owning HM, notes required) → catalog AVAILABLE + inventory `RELEASE`.
  Approve → request APPROVED + rental `RNT-…` AWAITING_DISPATCH (device stays RESERVED until Phase 6).
- inventory-service: `GET /rental-pool/assets`, `GET /rental-pool/assets/{id}`, `POST /assets/{id}/rental-status`
  (`RentalPoolQueryService`, `RentalPoolStatusService`); Flyway `V4__rental_pool_support.sql` and demo
  `V4_1__seed_rental_pool_demo_data.sql` (8 rental assets EQ-xxx-000101…108; the asset sequence moves to 108).
- auth-service: `GET/PUT /api/auth/me/profile` (renter's own profile); Flyway `V2__add_renter_profile_details.sql`, `V2_1__…`.
- Settings (`app.rental.*` in rental-service): `max-days` (90), `max-pending-per-renter` (5), `recent-request-limit` (5).
- Demo: EXT-DEMO-01 has RR-000001 PENDING (RC-000003 ECG, MCGH, reserved), RR-000002 REJECTED, RC-000006 in the cart.
- Tests: `BookabilityCheckerTest`, `RentalServiceIntegrationTest`, inventory `RentalPoolIntegrationTest`, auth profile tests.

## Phase 6 rental operations (logistics-service + rental / inventory / maintenance additions)

- Approve a rental → rental-service asks logistics-service for a RENTAL_DELIVERY job (logistics notifies the
  Logistics role). Logistics assigns a driver → delivery PACKED, driver BUSY, rental DISPATCHED, asset IN_TRANSIT,
  and a random 6-digit OTP (`SecureRandom`) is sent ONLY in a notification to the receiver (renter by user id;
  for a return, the owning Hospital Manager). Only a BCrypt hash is stored; the OTP is never in a response or log.
- Stages go one step at a time: PACKED → SHIPPED → IN_TRANSIT → REACHED_DESTINATION; DELIVERED only via
  `verify-otp`. Wrong OTPs are counted; after `app.otp.max-attempts` (5) the delivery is locked until the receiver
  uses "resend OTP". Correct OTP → rental ACTIVE + asset RENTED (custody WITH_RENTER), or return DELIVERED_TO_HOSPITAL.
- Extensions (renter asks, owning HM approves/rejects), returns (renter) and recalls (owning HM, URGENT pickup for
  CRITICAL/HIGH) create RETURN_PICKUP jobs. HM "confirm receipt" → maintenance-service opens the POST_RETURN ticket +
  sanitization request, inventory `MARK_RETURNED` (maintenance REQUIRED, sanitization PENDING). When maintenance
  certifies and sanitization cleans, inventory calls rental `POST /api/rental/internal/assets/{id}/ready` after the
  commit (fire-and-forget) → return/rental RETURNED, catalog AVAILABLE. HM "Complete return" is the manual fallback.
- Rentals approved BEFORE Phase 6 have no delivery job: Inventory Manager / Group Admin calls
  `POST /api/rental/internal/rentals/{rentalId}/create-delivery-job` once per rental.
- A failing cross-service call that changes state rolls everything back and answers 503 (or passes on the
  other service's 400/403/404 message).
- Flyway: logistics `V1__create_tables.sql` + `V1_1__seed_demo_data.sql` (drivers DP-001…004, job LJ-000001);
  rental `V2__rental_operations.sql` + `V2_1__seed_active_rental.sql` (RNT-000101 ACTIVE for EXT-DEMO-01, RC-000007
  / EQ-MON-000107 of SJSTC); inventory `V5_1__seed_active_rental_demo_data.sql` (that asset RENTED).
- Tests: `LogisticsServiceIntegrationTest`, rental `RentalOperationsIntegrationTest`, inventory
  `RentalPoolIntegrationTest` (new transitions + hook), maintenance `RentalChecksIntegrationTest`.

## Phase 8 form validation + Eureka

- `common-lib` `ValidationConstants`: `PHONE_REGEX` `^[6-9][0-9]{9}$` and `EMAIL_REGEX` (+ the messages, email max 120).
  Every request DTO phone/email field uses `@Pattern(regexp = ..., message = ...)` and
  `@JsonDeserialize(using = TrimToNullDeserializer.class)` (trims; empty = null, so an optional field is checked only
  when filled in). Emails are saved in lower case. A wrong field answers 400 with `fieldErrors.<field>` = the message.
- Phones are stored as 10 digits only. Flyway data fixes: auth `V3__normalize_phone_and_email.sql`, org
  `V2__normalize_phone_and_email.sql` (seeded hospital landlines → demo mobiles 9848050101/0202/0303/0404),
  maintenance `V2__normalize_ticket_contact_phone.sql`, logistics `V3__normalize_phone.sql`.
- New date checks: maintenance ticket `expectedDate` and sanitization `preferredDate`, inventory `schedule-pickup`
  `pickupDate` cannot be in the past.
- `eureka-server` module (port 8761); all services + gateway are Eureka clients. Tests set `eureka.client.enabled: false`.

The API contracts are in `docs/phase-1-api-contract.md` … `docs/phase-6-api-contract.md`.
