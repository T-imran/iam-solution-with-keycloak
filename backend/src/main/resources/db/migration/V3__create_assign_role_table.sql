-- ============================================================
-- V3 : Create assign_role table
-- ============================================================
-- Links a user to a role, always within a scope context.
-- Roles are never global — every assignment has a scope.
--
-- scope_type : what kind of scope this assignment is bound to
--              BRANCH      → scoped to a branch (scope_id = branches.id)
--              DESIGNATION → scoped to a designation (scope_id = designations.id)
--              GLOBAL      → system-level admin, scope_id is null
--
-- scope_id   : the ID of the record in the corresponding scope table.
--              Intentionally not a FK — the scope tables (branches,
--              designations) do not exist yet. The reference is
--              enforced at the application layer for now and a proper
--              FK can be added per scope type in a future migration
--              once those tables exist.
--
-- Example rows:
--   user 101 | role 2 (MANAGER)  | BRANCH      | 5001  → Manager at Dhaka
--   user 101 | role 3 (VIEWER)   | BRANCH      | 5002  → Viewer at Chittagong
--   user 102 | role 4 (APPROVER) | DESIGNATION | 7001  → Approver as VP of Loan
--   user 103 | role 1 (SYSADMIN) | GLOBAL      | null  → System admin, no scope
-- ============================================================

CREATE TABLE assign_role (
                             id              BIGSERIAL       PRIMARY KEY,

                             user_id         BIGINT          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                             role_id         BIGINT          NOT NULL REFERENCES roles (id) ON DELETE CASCADE,

    -- Generic scope mechanism
                             scope_type      VARCHAR(20)     NOT NULL
                                 CHECK (scope_type IN ('BRANCH', 'DESIGNATION', 'GLOBAL')),
                             scope_id        BIGINT,         -- null when scope_type = GLOBAL

    -- A user cannot have the same role twice under the same scope
                             CONSTRAINT uq_user_role_scope UNIQUE (user_id, role_id, scope_type, scope_id),

    -- Audit
                             assigned_at     TIMESTAMP       NOT NULL DEFAULT NOW(),
                             assigned_by     BIGINT          REFERENCES users (id) ON DELETE SET NULL
);

-- Indexes for common access patterns
CREATE INDEX idx_assign_role_user_id              ON assign_role (user_id);
CREATE INDEX idx_assign_role_role_id              ON assign_role (role_id);
CREATE INDEX idx_assign_role_scope                ON assign_role (scope_type, scope_id);
CREATE INDEX idx_assign_role_user_scope           ON assign_role (user_id, scope_type, scope_id);