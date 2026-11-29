# EventEase — Smart Event Booking and Seat Management System

EventEase is a full-stack, concurrency-safe event booking and seat management platform built for the **Snovasys Fresher Hiring Challenge 2026**. It enables **Organisers** to publish capacity-controlled events and **Users** to browse live seat availability, create temporary seat holds with a configurable TTL, confirm bookings idempotently, and cancel holds or bookings without overselling or double-releasing inventory.

---

## Features

- **Role-Based Authentication & Authorization**:
  - Registration and login with **BCrypt** password hashing and stateless **JWT** authentication (`USER` and `ORGANISER` roles).
  - Server-side ownership verification using Spring Security's `SecurityContextHolder` (never trusting client-supplied user IDs).
- **Event Management (Organisers)**:
  - Create events with name, description, venue, future date/time, and positive seat capacity.
  - Capacity modification is blocked (`409 Conflict`) once holds or bookings exist.
  - View owned events, attendee bookings, and live inventory reconciliation status.
- **Seat Holds & Automatic Expiry (Users)**:
  - Reserve `1..N` seats with a configurable TTL (default `120` seconds).
  - Live countdown timer in the frontend (authoritative expiry enforced by PostgreSQL `expires_at` timestamps).
  - Dual expiry mechanism: `@Scheduled` background expiry worker + lazy expiry on availability/hold/confirm reads.
- **Database-Level Concurrency Guarantees**:
  - **G1 – No Overselling**: Atomic PostgreSQL conditional `UPDATE events SET available_seats = available_seats - :qty WHERE id = :id AND available_seats >= :qty` plus `CHECK (available_seats >= 0 AND available_seats <= capacity)`.
  - **G2 – Automatic Hold Expiration**: Conditional `ACTIVE -> EXPIRED` transition executed in isolated `REQUIRES_NEW` transactions so expired holds release seats exactly once.
  - **G3 – Idempotent Confirmation**: Client-generated `Idempotency-Key` + SHA-256 `request_fingerprint`, persisted with `UNIQUE (user_id, idempotency_key)` and `UNIQUE (hold_id)`. Simultaneous retries return the original booking; conflicting reuse returns `409 Conflict`.
  - **G4 – Server-Side Ownership**: Authenticated user ID read exclusively from JWT principal.
  - **G5 – Inventory Reconciliation**: Diagnostic endpoint (`GET /api/reconciliation/events`) verifying `available_seats == capacity - active_holds - confirmed_bookings`.

---

## Architecture & Tech Stack

- **Frontend**: React 18, Vite, JavaScript, React Router, Axios, Tailwind CSS, Lucide Icons
- **Backend**: Java 21, Spring Boot 3.4.1, Spring Web, Spring Security (JWT via `jjwt`), Spring Data JPA / Hibernate, Bean Validation, Flyway, Spring Actuator, Maven
- **Database**: PostgreSQL (Flyway-managed schema)
- **Testing**: JUnit 5, Mockito, Spring Boot Test (`MockMvc`), Real PostgreSQL (`Testcontainers` when Docker is available, with automatic `embedded-postgres` fallback), Postman collection

---

## Database Design

Flyway migration: [`backend/src/main/resources/db/migration/V1__init_schema.sql`](backend/src/main/resources/db/migration/V1__init_schema.sql)

- **`users`**: `id`, `name`, `email` (unique), `password` (BCrypt), `role` (`USER` | `ORGANISER`), `created_at`
- **`events`**: `id`, `organiser_id` (FK -> `users`), `name`, `description`, `venue`, `event_date`, `capacity` (`> 0`), `available_seats` (`0..capacity`), `created_at`
- **`holds`**: `id`, `user_id` (FK -> `users`), `event_id` (FK -> `events`), `quantity` (`> 0`), `status` (`ACTIVE` | `CONFIRMED` | `EXPIRED` | `CANCELLED`), `created_at`, `expires_at` (`> created_at`)
- **`bookings`**: `id`, `user_id` (FK -> `users`), `event_id` (FK -> `events`), `hold_id` (unique FK -> `holds`), `quantity` (`> 0`), `idempotency_key`, `request_fingerprint`, `status` (`CONFIRMED` | `CANCELLED`), `created_at`, `cancelled_at`, unique `(user_id, idempotency_key)`

---

## API Endpoints

### Public / Health
- `GET /api/health` — Database and service health check
- `GET /actuator/health` — Spring Actuator health probe
- `POST /api/auth/register` — Register `USER` or `ORGANISER`
- `POST /api/auth/login` — Authenticate and receive JWT

### Authenticated (`USER` & `ORGANISER`)
- `GET /api/auth/me` — Current user profile
- `GET /api/events` — List all events with live counts
- `GET /api/events/{id}` — Event details
- `GET /api/events/{id}/availability` — Live capacity, available seats, active holds, confirmed bookings

### Attendee (`USER` role)
- `POST /api/events/{id}/holds` — Hold `1..N` seats
- `GET /api/holds/{id}` — View own hold
- `DELETE /api/holds/{id}` — Cancel own active hold
- `POST /api/holds/{id}/confirm` — Confirm hold (requires `Idempotency-Key` header)
- `DELETE /api/bookings/{id}` — Cancel own confirmed booking
- `GET /api/bookings/my` — View own holds and bookings history

### Organiser (`ORGANISER` role)
- `POST /api/events` — Create event
- `GET /api/organiser/events` — List own events
- `PUT /api/organiser/events/{id}` — Update own event (capacity locked once holds/bookings exist)
- `GET /api/organiser/events/{id}/bookings` — View bookings for own event
- `GET /api/reconciliation/events` & `GET /api/reconciliation/events/{id}` — Inventory reconciliation report

A ready-to-import Postman collection is available at [`postman/EventEase.postman_collection.json`](postman/EventEase.postman_collection.json).

---

## Local Installation & Running

### Prerequisites
- Java 21+ (or JDK 22)
- Maven 3.9+
- Node.js 20+ and npm
- PostgreSQL 16 (or Docker via `docker-compose.yml`)

### 1. Start PostgreSQL
```bash
docker compose up -d
```
Or point `SPRING_DATASOURCE_URL`, `DB_USERNAME`, and `DB_PASSWORD` to your local PostgreSQL database.

### 2. Configure Environment Variables
Copy `.env.example` to `.env` (never commit `.env`):
- `SPRING_DATASOURCE_URL` (e.g. `jdbc:postgresql://localhost:5432/eventease`)
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET` (at least 32 characters)
- `CORS_ALLOWED_ORIGINS` (e.g. `http://localhost:5173`)
- `HOLD_TTL_SECONDS` (default `120`)
- `VITE_API_BASE_URL` (e.g. `http://localhost:8080/api`)

### 3. Run the Backend
```bash
cd backend
mvn spring-boot:run
```

### 4. Run the Frontend
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

---

## Running Tests

Backend integration and concurrency tests run against **real PostgreSQL** (Testcontainers when Docker is running, or Zonky Embedded PostgreSQL binaries when Docker is unavailable):

```bash
cd backend
mvn test
```

Frontend production build check:
```bash
cd frontend
npm run build
```

---

## Deployment Guide

### Database (Managed PostgreSQL)
Create a managed PostgreSQL database on Render, Neon, or Supabase and copy its JDBC URL, username, and password.

### Backend (Render via Docker / `render.yaml`)
1. Connect your repository to Render using [`render.yaml`](render.yaml) (rootDir `backend`, Dockerfile `./Dockerfile`).
2. Set environment variables:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:<port>/<db>?sslmode=require`
   - `DB_USERNAME=<user>`
   - `DB_PASSWORD=<password>`
   - `JWT_SECRET=<strong-random-64-char-secret>`
   - `CORS_ALLOWED_ORIGINS=https://<your-vercel-domain>.vercel.app`
3. Verify `GET https://<your-backend>.onrender.com/api/health` returns `{"success":true,"data":{"status":"UP","database":"UP"}}`.

### Frontend (Vercel)
1. Import the `frontend/` directory into Vercel (Vite preset).
2. [`frontend/vercel.json`](frontend/vercel.json) handles client-side React Router rewrites.
3. Set `VITE_API_BASE_URL=https://<your-backend>.onrender.com/api`.
4. Deploy and test in a private/incognito browser window across registration, login, event creation, hold countdown, idempotent confirmation, and cancellation.

---

## Known Limitations
- **Stateless JWT Logout**: Logout removes the token client-side; adding a Redis/DB token denylist can support server-side revocation before token expiration if required.
- **No Payment Gateway**: Booking confirmation represents seat reservation finalization without external payment processing.
- **Single-Region Scheduler**: `@Scheduled` expiry uses atomic row transitions so multiple instances won't double-release seats, though high-scale deployments can add ShedLock or a dedicated job queue.
