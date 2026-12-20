# Phase 8 — Form validation rules + Eureka service discovery

> Owner request (2026-12-20): strict phone and email validation on every form, and a Eureka server.
> This changes the earlier decision "No Eureka" (CLAUDE.md decisions log, 2026-12-18).

## 1. Validation rules (same on frontend AND backend)

| Field | Rule | Error message |
|---|---|---|
| Phone (every phone field) | exactly **10 digits**, first digit **6, 7, 8 or 9** → regex `^[6-9][0-9]{9}$` | "Enter a valid 10-digit mobile number starting with 6, 7, 8 or 9." |
| Email (every email field) | regex `^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$`, max 120 chars, stored in lower case | "Enter a valid email address (e.g., name@hospital.org)." |

- Phone numbers are **stored as the 10 digits only** (no `+91`, spaces or dashes). The UI shows them as `+91 98480 10002`
  with one helper (`formatPhone` in `src/utils/format.js`). Inputs: `type="tel"`, `inputMode="numeric"`, `maxLength={10}`,
  only digits are kept while typing; the field shows the rule as a hint.
- Optional phone fields (e.g. ticket contact phone) are checked only when filled in.
- Backend: the two regexes and messages live in ONE place, `common-lib` `ValidationConstants`
  (`PHONE_REGEX`, `PHONE_MESSAGE`, `EMAIL_REGEX`, `EMAIL_MESSAGE`), used with `@Pattern(regexp = ..., message = ...)`
  on every request DTO field (`@Email` alone is too loose: it accepts `a@b`). The server trims the values and lower-cases emails.
- Frontend: regexes in `src/constants/validationRules.js`; `validatePhone`, `validateOptionalPhone`, `validateEmail` in
  `src/utils/validators.js` use them. Every form with these fields uses those functions.

Fields covered (at least): auth `RegisterRequest`, `CreateUserRequest`, `UpdateUserRequest`, `UpdateRenterProfileRequest`;
org `HospitalRequest`; logistics `PersonnelRequest`; maintenance `CreateTicketRequest.contactPhone`; any other request DTO
with a phone/email field. Frontend: Sign Up, Employee form, Hospital form, Renter profile form, Raise ticket form,
logistics personnel form (if present), and any other form found.

### Existing data
New Flyway migrations (never edit old files) convert existing phone values to the 10-digit format:
remove everything that is not a digit; if 12 digits starting with `91`, drop the `91`. A value that still does not match
the rule (the hospital landlines like `+91-40-5550-0101`) is replaced by a fixed demo mobile number in the same migration,
written out per row so it is easy to read. Emails are lower-cased. Same in every schema that stores phones
(auth users + renter_profile, org hospital, logistics delivery_personnel, maintenance ticket contact phone, any snapshot copies).

### Other form checks (audit)
While touching the forms, check every form for: required fields marked and checked, numbers that must be positive,
dates that cannot be in the past where that makes sense (rental dates, preferred dates), max lengths matching the DB columns.
Fix gaps on both sides; the backend is the final judge, the frontend shows the message before sending.

## 2. Eureka service discovery

- New Maven module **`eureka-server`** (port **8761**), `@EnableEurekaServer`, `spring-cloud-starter-netflix-eureka-server`.
  It does not register itself. Dashboard: http://localhost:8761.
- Every service (auth, org, inventory, maintenance, logistics, rental) and the **api-gateway** become Eureka clients
  (`spring-cloud-starter-netflix-eureka-client`), registered under their `spring.application.name`
  (`auth-service`, `org-service`, ...). URL from config: `eureka.client.service-url.defaultZone: ${EUREKA_URL:http://localhost:8761/eureka/}`.
- **Feign clients call other services by name** (`@FeignClient(name = "org-service")`, no `url`), load-balanced through
  Spring Cloud LoadBalancer. The old `app.services.*-url` settings are removed (or kept only where tests need them).
- **Gateway routes** use `lb://<service-name>` instead of `http://localhost:<port>`.
- Tests must not need a running Eureka: test config sets `eureka.client.enabled: false` and Feign clients stay mocked
  (or use `spring.cloud.discovery.client.simple.instances` where a test calls a real URL).
- Start order: database → **eureka-server** → org → auth → inventory → maintenance → logistics → rental → api-gateway → frontend.
  A service started before Eureka keeps retrying and registers when Eureka is up (it must not crash).
