-- ============================================================
-- V1 : Create users table
-- ============================================================
-- This is the core UMS user record.
-- keycloak_id is the bridge to Keycloak — stores the "sub" claim
-- from the JWT. Populated after successful Keycloak sync.
-- Until keycloak_id is set, sync_status = PENDING and the
-- user cannot log in (Keycloak does not know them yet).
--
-- username is independent of email — a user may have
-- a system username that differs from their email address.
-- ============================================================

CREATE TABLE users (
                       id                  BIGSERIAL       PRIMARY KEY,

    -- Identity
                       username            VARCHAR(100)    NOT NULL UNIQUE,
                       email               VARCHAR(255)    NOT NULL UNIQUE,
                       first_name          VARCHAR(100)    NOT NULL,
                       last_name           VARCHAR(100)    NOT NULL,

    -- Keycloak bridge
    -- Null until Keycloak sync completes successfully
                       keycloak_id         VARCHAR(36)     UNIQUE,

    -- Lifecycle
                       is_active           BOOLEAN         NOT NULL DEFAULT TRUE,
                       sync_status         VARCHAR(20)     NOT NULL DEFAULT 'PENDING'
                           CHECK (sync_status IN ('PENDING', 'ACTIVE', 'FAILED')),

    -- Audit
                       created_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
                       updated_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
                       created_by          BIGINT          -- FK to users.id added later (self-reference)
    -- nullable: first system user has no creator
);

-- Indexes for the most common lookups
CREATE INDEX idx_users_keycloak_id     ON users (keycloak_id);
CREATE INDEX idx_users_username        ON users (username);
CREATE INDEX idx_users_email           ON users (email);
CREATE INDEX idx_users_sync_status     ON users (sync_status);