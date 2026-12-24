--liquibase formatted sql

-- Account service schema: the first set of tables.
-- Matches the "DB: Account service" diagram on the FigJam board.
-- Never edit a changeset after it has run anywhere: add a new file (002-...) instead.

--changeset rideapp:001-create-users
CREATE TABLE users (
    id          UUID PRIMARY KEY,
    phone       VARCHAR(20)  NOT NULL UNIQUE,          -- E.164, e.g. +14795550100
    email       VARCHAR(254),
    name        VARCHAR(80),                           -- null until sign-up is finished
    role        VARCHAR(10)  NOT NULL DEFAULT 'RIDER', -- RIDER, DRIVER, ADMIN
    status      VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE',-- ACTIVE, SUSPENDED, DELETED
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT users_role_chk   CHECK (role IN ('RIDER', 'DRIVER', 'ADMIN')),
    CONSTRAINT users_status_chk CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DELETED'))
);
CREATE UNIQUE INDEX users_email_lower_uk ON users (LOWER(email));
--rollback DROP TABLE users;

--changeset rideapp:001-create-rider-profiles
CREATE TABLE rider_profiles (
    user_id     UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    rating_avg  NUMERIC(3, 2),
    trip_count  INTEGER NOT NULL DEFAULT 0
);
--rollback DROP TABLE rider_profiles;

--changeset rideapp:001-create-driver-profiles
CREATE TABLE driver_profiles (
    user_id          UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    plan             VARCHAR(12) NOT NULL DEFAULT 'COMMISSION', -- COMMISSION or PRO
    approval_status  VARCHAR(10) NOT NULL DEFAULT 'PENDING',    -- PENDING, APPROVED, REJECTED
    rating_avg       NUMERIC(3, 2),
    trip_count       INTEGER NOT NULL DEFAULT 0,
    approved_at      TIMESTAMPTZ,
    CONSTRAINT driver_plan_chk     CHECK (plan IN ('COMMISSION', 'PRO')),
    CONSTRAINT driver_approval_chk CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED'))
);
--rollback DROP TABLE driver_profiles;

--changeset rideapp:001-create-vehicles
CREATE TABLE vehicles (
    id            UUID PRIMARY KEY,
    driver_id     UUID NOT NULL REFERENCES driver_profiles (user_id) ON DELETE CASCADE,
    make          VARCHAR(40) NOT NULL,
    model         VARCHAR(40) NOT NULL,
    year          INTEGER     NOT NULL,
    color         VARCHAR(20) NOT NULL,
    plate         VARCHAR(12) NOT NULL UNIQUE,
    vehicle_type  VARCHAR(10) NOT NULL, -- SEDAN, MINI_SUV, SUV
    active        BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT vehicle_type_chk CHECK (vehicle_type IN ('SEDAN', 'MINI_SUV', 'SUV'))
);
CREATE INDEX vehicles_driver_idx ON vehicles (driver_id);
--rollback DROP TABLE vehicles;

--changeset rideapp:001-create-driver-documents
CREATE TABLE driver_documents (
    id           UUID PRIMARY KEY,
    driver_id    UUID NOT NULL REFERENCES driver_profiles (user_id) ON DELETE CASCADE,
    doc_type     VARCHAR(20) NOT NULL,  -- LICENSE, INSURANCE, REGISTRATION
    file_url     VARCHAR(500) NOT NULL,
    status       VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    expires_at   DATE,
    reviewed_by  UUID,                  -- admin user id
    reviewed_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT doc_type_chk   CHECK (doc_type IN ('LICENSE', 'INSURANCE', 'REGISTRATION')),
    CONSTRAINT doc_status_chk CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);
CREATE INDEX driver_documents_driver_idx ON driver_documents (driver_id);
CREATE INDEX driver_documents_expiry_idx ON driver_documents (expires_at) WHERE status = 'APPROVED';
--rollback DROP TABLE driver_documents;

--changeset rideapp:001-create-background-checks
CREATE TABLE background_checks (
    id            UUID PRIMARY KEY,
    driver_id     UUID NOT NULL REFERENCES driver_profiles (user_id) ON DELETE CASCADE,
    provider_ref  VARCHAR(100),          -- Checkr report id
    status        VARCHAR(10) NOT NULL DEFAULT 'PENDING', -- PENDING, CLEAR, CONSIDER, FAILED
    completed_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT bg_status_chk CHECK (status IN ('PENDING', 'CLEAR', 'CONSIDER', 'FAILED'))
);
CREATE INDEX background_checks_driver_idx ON background_checks (driver_id);
--rollback DROP TABLE background_checks;

--changeset rideapp:001-create-saved-places
CREATE TABLE saved_places (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    label       VARCHAR(30)  NOT NULL,   -- Home, Work, Gym...
    address     VARCHAR(200) NOT NULL,
    lat         DOUBLE PRECISION NOT NULL,
    lng         DOUBLE PRECISION NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX saved_places_user_idx ON saved_places (user_id);
--rollback DROP TABLE saved_places;

--changeset rideapp:001-create-otp-codes
-- Login: one-time codes sent by SMS. Only a hash of the code is stored.
CREATE TABLE otp_codes (
    id             UUID PRIMARY KEY,
    phone          VARCHAR(20)  NOT NULL,
    code_hash      VARCHAR(64)  NOT NULL,
    attempts_left  INTEGER      NOT NULL,
    expires_at     TIMESTAMPTZ  NOT NULL,
    consumed       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX otp_codes_phone_idx ON otp_codes (phone, created_at DESC);
--rollback DROP TABLE otp_codes;

--changeset rideapp:001-create-refresh-tokens
-- Login: long-lived refresh tokens (opaque, stored as a hash, rotated on each use).
CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX refresh_tokens_user_idx ON refresh_tokens (user_id);
--rollback DROP TABLE refresh_tokens;
