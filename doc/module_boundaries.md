# Module Boundaries

> This file defines what each module owns, what it does not own,
> and how modules are allowed to communicate.
> Before adding code to any module, verify it belongs there.
> Before creating a new module, check if it fits an existing one.

---

## Module Map

```
backend/src/main/java/com/ums/
│
├── modules/
│   ├── auth/           ← Security context, token validation, current user resolution
│   ├── users/          ← User lifecycle: create, update, disable, sync to Keycloak
│   ├── roles/          ← Role definitions and assigning roles to users
│   ├── applications/   ← Application → Service → Module → Feature hierarchy
│   ├── menus/          ← Menu tree per role per application (consumed by client apps)
│   ├── policies/       ← Password policy definitions and enforcement rules
│   ├── approvals/      ← Approval workflow for user registration and role changes
│   └── notifications/  ← Notification triggers and delivery (start minimal)
│
├── shared/
│   ├── exception/      ← Global exception types and @RestControllerAdvice
│   ├── response/       ← Standard API response wrapper
│   └── audit/          ← Audit logging (added later, cross-cutting concern)
│
├── infrastructure/
│   ├── keycloak/       ← Keycloak Admin API client (sync operations)
│   └── config/         ← Spring Security config, Keycloak resource server setup
│
└── UmsApplication.java
```

---

## Module Responsibilities

### `auth`
**Owns:** Reading the current authenticated user from the JWT token. Providing a `CurrentUser` object to other modules.
**Does not own:** User creation, role assignment, login UI (that's Keycloak).
**Key class:** `CurrentUserResolver` — extracts `keycloak_id` from the JWT `sub` claim and resolves it to your `User`.

---

### `users`
**Owns:** The `User` entity, user creation, profile updates, enable/disable, and triggering the Keycloak sync.
**Does not own:** Authentication, role definitions, permission checks.
**External calls:** Calls `infrastructure/keycloak` to push user creation/updates to Keycloak.
**Key rule:** User is always created in your DB first. If the Keycloak sync fails, the operation is rolled back or flagged for retry.

---

### `roles`
**Owns:** The `Role` entity, `RoleAssignment` (user ↔ role with scope), and APIs for assigning/removing roles.
**Does not own:** What permissions a role gives (that's `applications` + `menus`).
**Note on scope:** See `database-notes.md` for the scope design. Roles are never global — they are always assigned with a scope context.

---

### `applications`
**Owns:** The full hierarchy: `ApplicationConfig → ServiceConfig → ModuleConfig → Feature`.
**Does not own:** Which users or roles can access features (that's `roles` + `menus`).
**This module is the configuration backbone.** Without it, there is nothing to assign roles to.

---

### `menus`
**Owns:** Building the permission-aware menu tree for a given user in a given application.
**Does not own:** The raw feature definitions (from `applications`) or role assignments (from `roles`).
**This module is the output layer** — client apps call its API to ask "what menus should I show this user?"
**Key rule:** This module reads from `applications` and `roles` but never writes to them.

---

### `policies`
**Owns:** Password policy configuration (min length, complexity rules, expiry, lockout).
**Does not own:** Enforcing the policy at login (Keycloak does that). UMS configures it in Keycloak via Admin API.

---

### `approvals`
**Owns:** The approval workflow when a user registers themselves or when a role change requires sign-off.
**Start minimal:** An `Approval` entity with status (PENDING / APPROVED / REJECTED), a requestor, an approver, and a reference to what is being approved. Nothing more until needed.

---

### `notifications`
**Owns:** Sending notifications when events happen (user created, role assigned, approval completed).
**Start minimal:** A `Notification` entity and a simple service that saves notification records. No email/SMS integration yet.

---

## What is In Scope for the First Vertical Slice

The first slice establishes the foundation. Everything else is out of scope until this works end-to-end.

**In scope:**
- Spring Boot running and connecting to PostgreSQL
- Keycloak resource server configured (JWT validation working)
- `users` module: create user, list users (syncs to Keycloak)
- `roles` module: create role, assign role to user with scope
- `auth` module: current user resolution from JWT

**Explicitly out of scope for now:**
- `menus` module (needs `applications` and `roles` to be stable first)
- `approvals` module
- `notifications` module
- `policies` module
- Audit logging
- AD/LDAP federation
- Time-based access rules

---

## Cross-Module Communication Rules

1. Module A calls Module B through Module B's **service layer only**
2. Module A never imports Module B's repository, entity, or mapper
3. Shared types (like `CurrentUser`) live in `shared/` not in any module
4. If two modules need the same data shape, put it in `shared/` — do not duplicate