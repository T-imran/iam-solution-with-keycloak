-- ============================================================
-- V2 : Create roles table
-- ============================================================
-- Roles are definitions only — a name and description.
-- They carry no permissions themselves.
-- Permissions come from feature assignments (later modules).
-- A role only means something when assigned to a user
-- via the assign_role table (V3).
-- ============================================================

CREATE TABLE roles (
                       id              BIGSERIAL       PRIMARY KEY,

                       name            VARCHAR(100)    NOT NULL UNIQUE,
                       description     VARCHAR(255),
                       is_active       BOOLEAN         NOT NULL DEFAULT TRUE,

    -- Audit
                       created_at      TIMESTAMP       NOT NULL DEFAULT NOW(),
                       updated_at      TIMESTAMP       NOT NULL DEFAULT NOW(),
                       created_by      BIGINT          REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_roles_name ON roles (name);