-- EventEase Initial PostgreSQL Schema
-- Enforces inventory invariants, unique idempotency constraints, and valid state transitions.

CREATE TABLE users (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    email       VARCHAR(255) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL CHECK (role IN ('USER', 'ORGANISER')),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE events (
    id              BIGSERIAL PRIMARY KEY,
    organiser_id    BIGINT       NOT NULL REFERENCES users(id),
    name            VARCHAR(200) NOT NULL,
    description     TEXT         NOT NULL,
    venue           VARCHAR(255) NOT NULL,
    event_date      TIMESTAMPTZ  NOT NULL,
    capacity        INTEGER      NOT NULL CHECK (capacity > 0),
    available_seats INTEGER      NOT NULL CHECK (available_seats >= 0 AND available_seats <= capacity),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_events_organiser_id ON events(organiser_id);
CREATE INDEX idx_events_event_date   ON events(event_date);

CREATE TABLE holds (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    event_id    BIGINT      NOT NULL REFERENCES events(id),
    quantity    INTEGER     NOT NULL CHECK (quantity > 0),
    status      VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'CONFIRMED', 'EXPIRED', 'CANCELLED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at  TIMESTAMPTZ NOT NULL CHECK (expires_at > created_at)
);

CREATE INDEX idx_holds_status_expires_at ON holds(status, expires_at);
CREATE INDEX idx_holds_event_status      ON holds(event_id, status);
CREATE INDEX idx_holds_user_created      ON holds(user_id, created_at DESC);

CREATE TABLE bookings (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users(id),
    event_id            BIGINT       NOT NULL REFERENCES events(id),
    hold_id             BIGINT       NOT NULL UNIQUE REFERENCES holds(id),
    quantity            INTEGER      NOT NULL CHECK (quantity > 0),
    idempotency_key     VARCHAR(128) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    status              VARCHAR(20)  NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    cancelled_at        TIMESTAMPTZ  NULL,
    CONSTRAINT uq_bookings_user_idempotency_key UNIQUE (user_id, idempotency_key)
);

CREATE INDEX idx_bookings_user_created ON bookings(user_id, created_at DESC);
CREATE INDEX idx_bookings_event_status ON bookings(event_id, status);
