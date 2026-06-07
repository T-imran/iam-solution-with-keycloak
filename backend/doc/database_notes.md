# Database Notes

> This file documents every significant data design decision in this project.
> Before changing a table structure, read the decision that shaped it.
> Before adding a column, check if it belongs on an existing table or needs a new one.

---

## General Conventions

| Convention | Rule |
|---|---|
| Naming | snake_case for all table and column names |
| Primary keys | `id` (bigserial) on all tables |
| Timestamps | Every table has `created_at` and `updated_at` |
| Created by | Every table has `created_by` (stores the UMS user id who created the record) |
| Soft delete | Not used yet. Physical deletes for now. Revisit if audit requirements demand it. |
| Booleans | `is_active`, `is_read`, etc. — always prefixed with `is_` |

---

## The Bridge Between UMS and Keycloak

Every user in UMS has a `keycloak_id` column.

```
users.keycloak_id = Keycloak's "sub" claim in the JWT
```

This is how UMS knows who is making an API request:
1. JWT arrives with `sub = "a3f2c1d4-..."`
2. UMS queries `SELECT * FROM users WHERE keycloak_id = 'a3f2c1d4-...'`
3. That user record is used for all permission checks

The `keycloak_id` is populated after step 4 of the user creation flow (see `keycloak-flow.md`).
Until it is populated, the user's `sync_status` is `PENDING` and they cannot log in.

---

## The Permission Hierarchy

This is the backbone of the whole system. Everything else connects to it.

```
application_config          ← "Loan Management System"
    └── service_config      ← "Loan Processing"
            └── module_config  ← "Loan Applications"
                    └── feature ← "Approve Loan" (path: /loans/approve)
                            └── menu_role ← this feature is visible in role X's menu
```

Each level is its own table with a foreign key up to its parent.
This tree is configured once by a System Admin and then used to build menus for all users.

**Why this structure?**
Client apps (App A, App B) do not manage their own menus.
They call the UMS menu API with their app code and the current user's token.
UMS returns exactly which menu items that user should see, based on their role and this hierarchy.

---

## The Role Assignment — How Scoped Roles Work

### The Problem This Solves

A simple `user_id + role_id` assignment would make roles global.
That means Ahmed would have the same role everywhere in the system — which is wrong.
Ahmed can be a Manager in Dhaka branch but only a Viewer in Chittagong branch.
In the future, a role might also be scoped by designation (job title/level) rather than branch.

### The Solution: Generic Scope on Role Assignment

Instead of hardcoding a `branch_id` column, the `assign_role` table uses a `scope_type` and `scope_id` pair.

```
assign_role table:
┌───────────┬─────────┬────────────┬──────────┐
│ user_id   │ role_id │ scope_type │ scope_id │
├───────────┼─────────┼────────────┼──────────┤
│ 101       │ 2       │ BRANCH     │ 5001     │  ← Ahmed is ROLE_MANAGER at Dhaka branch
│ 101       │ 3       │ BRANCH     │ 5002     │  ← Ahmed is ROLE_VIEWER at Chittagong branch
│ 102       │ 4       │ DESIGNATION│ 7001     │  ← Karim is ROLE_APPROVER as VP of Loan
└───────────┴─────────┴────────────┴──────────┘
```

### What `scope_type` and `scope_id` mean

- `scope_type` is an enum stored as a string: `BRANCH`, `DESIGNATION`, or `GLOBAL` (for system admins who need unrestricted access)
- `scope_id` is the ID of the record in whichever table that scope type corresponds to
    - If `scope_type = BRANCH`, then `scope_id` is a `branch.id`
    - If `scope_type = DESIGNATION`, then `scope_id` is a `designation.id`
    - If `scope_type = GLOBAL`, then `scope_id` is null

### Why This Design Is Flexible

When a new scope type is needed in the future (say, `DEPARTMENT` or `REGION`):
- Add the new enum value to `scope_type`
- Create the corresponding table (`departments`, `regions`)
- No changes to `assign_role` table structure
- No migration of existing data
- The application code adds one new resolver for that scope type

### What Queries Look Like

"What roles does Ahmed have at Dhaka branch?"
```sql
SELECT r.role_name
FROM assign_role ar
JOIN roles r ON ar.role_id = r.id
WHERE ar.user_id = 101
  AND ar.scope_type = 'BRANCH'
  AND ar.scope_id = 5001;
```

"What can Ahmed do anywhere?" (all his role assignments)
```sql
SELECT r.role_name, ar.scope_type, ar.scope_id
FROM assign_role ar
JOIN roles r ON ar.role_id = r.id
WHERE ar.user_id = 101;
```

---

## Table Overview

| Table | Purpose |
|---|---|
| `users` | Core user record, holds `keycloak_id` as bridge to Keycloak |
| `roles` | Role definitions (name, description) |
| `assign_role` | User ↔ Role with scope (scope_type + scope_id) |
| `application_config` | Top-level application registration |
| `service_config` | Services within an application |
| `module_config` | Modules within a service |
| `feature` | Features within a module, each with a path |
| `menu_role` | Which features are visible for which role in which application |
| `password_policy` | Password complexity and expiry rules |
| `approval` | Approval workflow records (pending/approved/rejected) |
| `session_management` | Login session tracking |
| `notification` | Notification records |
| `branches` | Branch registry (referenced by BRANCH scope type) |
| `designations` | Designation registry (referenced by DESIGNATION scope type) |

---

## Audit Columns (Every Table)

```sql
created_at   TIMESTAMP NOT NULL DEFAULT NOW()
updated_at   TIMESTAMP NOT NULL DEFAULT NOW()
created_by   BIGINT  -- FK to users.id (nullable for system-generated records)
```

These are not optional. Every table gets them. The `updated_at` column is maintained by a trigger or application-level logic.