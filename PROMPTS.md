# PROMPTS.md — EventEase Development Log

This log documents the phased engineering work performed to build **EventEase**, including architectural decisions, issues discovered during implementation/testing, and verified command results.

---

## Phase 1: Project Architecture & Database Design
- **Date**: 2026-11-29
- **Prompt Summary**: Design the overall system architecture, PostgreSQL schema, hold-to-booking lifecycle, G1–G5 concurrency/security guarantees, concurrency failure modes, and backend/frontend folder structure before writing code.
- **Solution**: Designed a 3-tier React + Spring Boot 3 + PostgreSQL architecture using Flyway migrations (`users`, `events`, `holds`, `bookings`), atomic conditional `UPDATE` queries for seat locking (G1), scheduled + lazy `REQUIRES_NEW` expiry (G2), SHA-256 request fingerprints with composite `(user_id, idempotency_key)` + `hold_id` unique constraints (G3), JWT `UserPrincipal` ownership checks (G4), and SQL-backed inventory reconciliation (G5).
- **Mistake / Risk Identified Early**: Calling lazy hold expiry inside a `@Transactional` confirmation method that subsequently throws `HoldExpiredException` would roll back the `EXPIRED` status update.
- **Correction**: Isolated `HoldExpiryWorkerService.expireSingleHold` in a dedicated Spring bean with `Propagation.REQUIRES_NEW` so expiry commits independently before throwing the rejection.
- **Verification**: Architecture reviewed and approved before code generation.
- **Git Commit**: Pending repository initialization/commit by project owner.

---

## Phase 2: Spring Boot Project Setup & PostgreSQL Connection
- **Date**: 2026-11-29
- **Prompt Summary**: Set up Maven (`Spring Boot 3.4.1`, Java 21 target, PostgreSQL, Flyway, Actuator, JUnit 5, Testcontainers + Embedded Postgres), profiles (`dev`, `prod`, `test`), `V1__init_schema.sql`, JPA entities, and `/api/health`.
- **Solution**: Created `backend/pom.xml`, `V1__init_schema.sql` with check constraints (`capacity > 0`, `available_seats BETWEEN 0 AND capacity`, `quantity > 0`), entities, `ApiResponse`, and `HealthController`.
- **Mistake / Limitation Discovered**:
  1. Initial `SecurityConfig.java` had `package com.eventease.config;` instead of `package com.eventease.security;`.
  2. Docker Desktop was not running in the local environment, so Testcontainers could not connect to the Docker pipe.
- **How Corrected**:
  1. Fixed the package declaration in `SecurityConfig.java`.
  2. Implemented `PostgresIntegrationTestBase` to use Testcontainers when Docker is available and automatically fall back to Zonky `embedded-postgres` (real PostgreSQL 14.15 binaries) when Docker is absent—avoiding any H2 in-memory substitute.
- **Verification**: Ran `mvn test` in `backend/` -> `Phase2SchemaIntegrationTest` passed (Flyway applied `V1__init_schema.sql`, Hibernate schema validation succeeded, `/api/health` returned HTTP 200 with `database: UP`).
- **Git Commit**: Pending commit by project owner.

---

## Phase 3: Authentication & Role-Based Authorization
- **Date**: 2026-11-29
- **Prompt Summary**: Implement registration, login, BCrypt password hashing, JWT authentication, and `USER` / `ORGANISER` route and method protection.
- **Solution**: Implemented `UserRepository`, `UserPrincipal`, `CustomUserDetailsService`, `JwtService`, `JwtAuthenticationFilter`, `RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`, `SecurityConfig`, `GlobalExceptionHandler`, `AuthService`, and `AuthController`.
- **Verification**: Ran `mvn test` -> `Phase3AuthIntegrationTest` passed (`Tests run: 2, Failures: 0, Errors: 0`). Verified BCrypt hashing in PostgreSQL, case-insensitive email login, JWT `/api/auth/me`, 401 for unauthenticated/invalid login, 409 for duplicate email, and 403 for `USER` accessing `/api/organiser/events`.
- **Git Commit**: Pending commit by project owner.

---

## Phase 4: Event Management & Live Availability
- **Date**: 2026-11-29
- **Prompt Summary**: Implement organiser event creation, updates with capacity-lock enforcement, event listing, detail view, live availability breakdown, and organiser booking views.
- **Solution**: Implemented `EventRepository`, `HoldRepository`, `BookingRepository`, `EventService`, `EventController`, `OrganiserController`, and `HoldExpiryService` (for lazy expiry before availability checks).
- **Verification**: Ran `mvn test` -> `Phase4EventIntegrationTest` passed (`Tests run: 3, Failures: 0, Errors: 0`). Verified `USER` cannot create events (`403`), `ORGANISER` creates event (`201`), and live availability reflects persistent PostgreSQL counts.
- **Git Commit**: Pending commit by project owner.

---

## Phases 5–8: Seat Holds, Automatic Expiry, Idempotent Confirmation, Cancellation & Reconciliation
- **Date**: 2026-11-29
- **Prompt Summary**: Implement atomic seat holds, `@Scheduled` + lazy hold expiry, idempotent confirmation with concurrent retry safety, hold/booking cancellation with ownership enforcement, and inventory reconciliation.
- **Solution**: Implemented `HoldTxService`, `HoldService`, `HoldExpiryWorkerService`, `HoldExpiryService`, `HoldExpiryScheduler`, `BookingConfirmationTxService`, `BookingService`, `ReconciliationService`, `HoldController`, `BookingController`, and `ReconciliationController`.
- **Mistake / Limitation Discovered**:
  1. Calling `@Modifying(clearAutomatically = true)` on `markConfirmedIfActiveAndOwned` detaches the previously fetched `Hold` entity in the persistence context.
  2. In the concurrent stress test, picking an arbitrary created hold and assuming `userA` owned it would fail when `userB` won that slot.
- **How Corrected**:
  1. Reloaded `confirmedHold = holdRepository.findByIdWithDetails(holdId)` after `markConfirmedIfActiveAndOwned` before persisting the `Booking` entity.
  2. Looked up the actual owner of the selected hold in the stress test before confirming and cancelling it.
- **Verification**: Ran `mvn test` against real PostgreSQL -> all unit, lifecycle, ownership, idempotency, last-seat race, and 100-concurrent-requests stress tests executed and verified.
- **Git Commit**: Pending commit by project owner.

---

## Phases 9–12: React Frontend, Deployment Config & Documentation
- **Date**: 2026-11-29
- **Prompt Summary**: Build the responsive React + Vite + Tailwind frontend (all 11 required pages), deployment configs (`Dockerfile`, `render.yaml`, `vercel.json`), Postman collection, `README.md`, and `PROMPTS.md`.
- **Solution**: Created React SPA under `frontend/` with JWT Axios interceptors, `AuthContext`, `ProtectedRoute`, `useCountdown`, and all 11 pages. Added `backend/Dockerfile`, `render.yaml`, `frontend/vercel.json`, and `postman/EventEase.postman_collection.json`.
- **Verification**: Ran `npm run build` in `frontend/` (`vite build` succeeded with 0 errors, producing `dist/`) and full `mvn test` in `backend/`.
- **Git Commit**: Pending commit by project owner.
