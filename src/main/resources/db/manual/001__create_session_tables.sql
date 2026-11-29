-- ============================================================================
-- Migration: 001__create_session_tables.sql
-- Service:   session-service
-- Database:  cazka (PostgreSQL 18)
-- Purpose:   Create Session-owned tables charging_sessions, tap_events, and
--            locker_operational_states per CAZKA ERD v0.4 with partial unique
--            indexes guaranteeing at most one ACTIVE session per card and
--            at most one ACTIVE session per locker.
--
-- Pre-checks (run manually before applying):
--   SELECT current_database(); -- expected: cazka
--   SELECT to_regclass('public.charging_sessions'),
--          to_regclass('public.tap_events'),
--          to_regclass('public.locker_operational_states');
-- ============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS charging_sessions (
    id                      UUID                     PRIMARY KEY,
    card_id                 UUID                     NOT NULL,
    station_id              UUID                     NOT NULL,
    locker_id               UUID                     NOT NULL,
    device_id               UUID                     NOT NULL,
    tariff_id               UUID                     NOT NULL,
    status                  VARCHAR(30)              NOT NULL,
    start_time              TIMESTAMP WITH TIME ZONE NOT NULL,
    rental_started_at       TIMESTAMP WITH TIME ZONE,
    energy_started_at       TIMESTAMP WITH TIME ZONE,
    initial_meter_wh        NUMERIC(12, 2),
    final_meter_wh          NUMERIC(12, 2),
    final_meter_recorded_at TIMESTAMP WITH TIME ZONE,
    end_time                TIMESTAMP WITH TIME ZONE,
    duration_seconds        INTEGER                  NOT NULL DEFAULT 0,
    total_energy_wh         NUMERIC(12, 2),
    base_cost_rp            BIGINT                   NOT NULL DEFAULT 0,
    rental_cost_rp          BIGINT                   NOT NULL DEFAULT 0,
    energy_cost_rp          BIGINT                   NOT NULL DEFAULT 0,
    total_cost_rp           BIGINT                   NOT NULL DEFAULT 0,
    estimated_pln_cost_rp   BIGINT                   NOT NULL DEFAULT 0,
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP WITH TIME ZONE,
    CONSTRAINT ck_charging_sessions_status CHECK (
        status IN ('ACTIVE', 'COMPLETED', 'FORCE_CLOSED_ADMIN', 'CANCELLED_TIMEOUT')
    ),
    CONSTRAINT ck_charging_sessions_duration_non_negative CHECK (duration_seconds >= 0),
    CONSTRAINT ck_charging_sessions_costs_non_negative CHECK (
        base_cost_rp >= 0
        AND rental_cost_rp >= 0
        AND energy_cost_rp >= 0
        AND total_cost_rp >= 0
        AND estimated_pln_cost_rp >= 0
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_charging_sessions_one_active_per_card
    ON charging_sessions (card_id)
    WHERE status = 'ACTIVE';

CREATE UNIQUE INDEX IF NOT EXISTS uq_charging_sessions_one_active_per_locker
    ON charging_sessions (locker_id)
    WHERE status = 'ACTIVE';

CREATE INDEX IF NOT EXISTS idx_charging_sessions_card_status
    ON charging_sessions (card_id, status);

CREATE INDEX IF NOT EXISTS idx_charging_sessions_locker_status
    ON charging_sessions (locker_id, status);

CREATE INDEX IF NOT EXISTS idx_charging_sessions_station_status
    ON charging_sessions (station_id, status);

CREATE INDEX IF NOT EXISTS idx_charging_sessions_start_time
    ON charging_sessions (start_time DESC);

CREATE TABLE IF NOT EXISTS tap_events (
    id              UUID                     PRIMARY KEY,
    device_id       UUID                     NOT NULL,
    locker_id       UUID,
    station_id      UUID,
    card_uid_hash   VARCHAR(64)              NOT NULL,
    card_id         UUID,
    tap_type        VARCHAR(15)              NOT NULL,
    result          VARCHAR(40)              NOT NULL,
    message         VARCHAR(255),
    idempotency_key VARCHAR(100)             NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_tap_events_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT ck_tap_events_tap_type CHECK (tap_type IN ('TAP_IN', 'TAP_OUT'))
);

CREATE INDEX IF NOT EXISTS idx_tap_events_locker_created_at
    ON tap_events (locker_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_tap_events_card_uid_hash_created_at
    ON tap_events (card_uid_hash, created_at DESC);

CREATE TABLE IF NOT EXISTS locker_operational_states (
    locker_id          UUID                     PRIMARY KEY,
    station_id         UUID                     NOT NULL,
    active_device_id   UUID,
    occupancy_status   VARCHAR(20)              NOT NULL DEFAULT 'AVAILABLE',
    door_state         VARCHAR(15)              NOT NULL DEFAULT 'CLOSED',
    lock_state         VARCHAR(15)              NOT NULL DEFAULT 'LOCKED',
    relay_state        VARCHAR(10)              NOT NULL DEFAULT 'OFF',
    current_session_id UUID,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_locker_operational_states_current_session
        FOREIGN KEY (current_session_id) REFERENCES charging_sessions (id),
    CONSTRAINT ck_locker_operational_states_occupancy CHECK (occupancy_status IN ('AVAILABLE', 'OCCUPIED')),
    CONSTRAINT ck_locker_operational_states_door CHECK (door_state IN ('OPEN', 'CLOSED')),
    CONSTRAINT ck_locker_operational_states_lock CHECK (lock_state IN ('LOCKED', 'UNLOCKED')),
    CONSTRAINT ck_locker_operational_states_relay CHECK (relay_state IN ('ON', 'OFF'))
);

CREATE INDEX IF NOT EXISTS idx_locker_operational_states_station_id
    ON locker_operational_states (station_id);

COMMIT;

-- ============================================================================
-- Post-check validation queries:
--   SELECT table_name FROM information_schema.tables
--    WHERE table_schema = 'public'
--      AND table_name IN ('charging_sessions', 'tap_events', 'locker_operational_states');
--
-- Rollback / Recovery Note (only if no operational data exists):
--   BEGIN;
--   DROP TABLE IF EXISTS locker_operational_states;
--   DROP TABLE IF EXISTS tap_events;
--   DROP TABLE IF EXISTS charging_sessions;
--   COMMIT;
-- ============================================================================
