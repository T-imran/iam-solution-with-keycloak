# CLAUDE.md — UMS Backend AI Development Guide

> Read this file at the start of every session. It defines the project, what is built,
> what is planned, the rules, and the Keycloak integration details.
> Do not invent rules. Do not deviate from the patterns here.

---

## What This Project Is

**UMS (User Management System)** — a Spring Boot middleware that acts as the backend for a custom-built IAM admin UI. The company chose Keycloak as the identity provider but does NOT use Keycloak's built-in UI. This Spring Boot app is the API layer between the custom frontend and Keycloak.

- **Framework:** Spring Boot 3.4.5, Java 21
- **Identity Provider:** Keycloak (all authentication, token issuance, session management)
- **Database:** PostgreSQL (for local UMS data — roles, menus, OTP, etc.)
- **Migrations:** Flyway
- **Port:** 8089

---

## Architecture in One Line

```
Custom Frontend → UMS Spring Boot API → Keycloak Admin API
                         ↑
                   PostgreSQL (local UMS data)
```

---

## Current Implementation State (What Is Built)

| Module | Status | Notes |
|---|---|---|
| `auth` | DONE | Login, refresh, logout, forgot-password (OTP flow), current user |
| `users` | DONE | CRUD via Keycloak (no local user DB yet — Keycloak-only mode) |
| `credential` | DONE | Admin password reset (SUPER_ADMIN only) |
| `otp` | DONE | SHA-256 hashed OTP in PostgreSQL, 5-min expiry, 5 attempts |
| `notification` | STUB | NotificationService prints to stdout — needs real email/SMS |
| `roles` | NOT BUILT | Planned — see module_boundaries.md |
| `applications` | NOT BUILT | Planned — permission hierarchy (app → service → module → feature) |
| `menus` | NOT BUILT | Planned — role-aware menu trees for client apps |
| `policies` | NOT BUILT | Planned — password policy config applied to Keycloak realm |
| `approvals` | NOT BUILT | Planned — approval workflow for user/role changes |
| Local `users` table | DEFERRED | User entity and UserRepository are commented out; system is Keycloak-only |

---

## Package Structure

```
src/main/java/com/era/ums/
├── UmsApplication.java
├── infrastructure/
│   ├── config/
│   │   ├── SecurityConfig.java          ← Spring Security + JWT resource server
│   │   └── OpenApiConfig.java           ← Swagger/OpenAPI setup
│   └── keycloak/
│       ├── KeycloakAdminClient.java     ← ONLY class that calls Keycloak Admin API
│       ├── KeycloakAuthClient.java      ← OAuth2 token exchange (login/refresh/logout)
│       ├── KeycloakSyncService.java     ← Facade over KeycloakAdminClient
│       ├── KeycloakProperties.java      ← @ConfigurationProperties binding
│       ├── KeycloakEndpoints.java       ← URL builder utility
│       └── dto/KeycloakUserRepresentation.java
├── modules/
│   ├── auth/        ← AuthController, AuthService, CurrentUserResolver, TokenResourceAccessService
│   ├── users/       ← UserController, UserService, UserMapper
│   ├── credential/  ← CredentialController, CredentialService
│   ├── otp/         ← OtpService, OtpRequest (JPA entity), OtpRequestRepository
│   └── notification/← NotificationService (stub)
└── shared/
    ├── auth/        ← CurrentUser (shared value object)
    ├── enums/       ← OtpRequestMethod, SyncStatus
    ├── exception/   ← UmsException hierarchy + GlobalExceptionHandler
    └── response/    ← ApiResponse<T>, PagedResponse<T>
```

---

## Rules (Non-Negotiable — See doc/backend_rules.md for Full Detail)

1. **Constructor injection only** — never `@Autowired` field injection
2. **Controllers call services only** — never repositories
3. **No entity leaves a module** — always use DTOs at boundaries
4. **Mappers are stateless** — no business logic inside mappers
5. **All errors go through GlobalExceptionHandler** — no try-catch in controllers
6. **Cross-module calls via service layer only** — never import another module's repository
7. **No `@Transactional` without a reason** — state your reason in a comment
8. **No premature abstraction** — no interfaces for services unless there is a real use case
9. **No `@Autowired`** — ever

---

## Keycloak Integration Rules

- **KeycloakAdminClient** is the ONLY class that calls the Keycloak Admin API HTTP endpoints
- **KeycloakAuthClient** handles token endpoint calls (login, refresh, logout)
- **KeycloakSyncService** is a facade — add methods here, delegate to KeycloakAdminClient
- Admin token is cached in KeycloakAdminClient with a 10-second safety buffer before expiry
- All user operations go through Keycloak — there is no local users table currently
- Mobile number is stored as a Keycloak user attribute (`attributes.mobileNumber`)
- `UPDATE_PASSWORD` required action in Keycloak = temporary password that user must change

### Keycloak Admin API Endpoints Used

| Operation | Method | Path |
|---|---|---|
| Create user | POST | `/admin/realms/{realm}/users` |
| List users | GET | `/admin/realms/{realm}/users?first=&max=&search=&username=&email=` |
| Count users | GET | `/admin/realms/{realm}/users/count` |
| Get user | GET | `/admin/realms/{realm}/users/{id}` |
| Update user | PUT | `/admin/realms/{realm}/users/{id}` |
| Reset password | PUT | `/admin/realms/{realm}/users/{id}/reset-password` |
| Token (login) | POST | `/realms/{realm}/protocol/openid-connect/token` |
| Logout | POST | `/realms/{realm}/protocol/openid-connect/logout` |
| JWKS (JWT validation) | GET | `/realms/{realm}/protocol/openid-connect/certs` |

---

## API Endpoints

### Public (no auth required)
| Method | Path | Action |
|---|---|---|
| POST | `/api/auth/login` | Login — returns tokens |
| POST | `/api/auth/refresh` | Refresh access token |
| POST | `/api/auth/logout` | Revoke refresh token |
| POST | `/api/auth/reset-password` | Change temporary password |
| POST | `/api/auth/forgot-password/request-otp` | Request OTP via email or mobile |
| POST | `/api/auth/forgot-password/verify-otp` | Verify OTP, get verification token |
| POST | `/api/auth/forgot-password/reset-password` | Reset password with verification token |

### Protected (JWT required)
| Method | Path | Action |
|---|---|---|
| GET | `/api/auth/me` | Current user from JWT |
| POST | `/api/users` | Create user in Keycloak |
| GET | `/api/users` | List users (paginated, search by name/email/username) |
| GET | `/api/users/suggest-password` | Generate a secure suggested password |
| GET | `/api/users/{userID}` | Get single user |
| PATCH | `/api/users/{userID}` | Partial update user |
| DELETE | `/api/users/{userID}` | Disable user (sets enabled=false in Keycloak) |
| PUT | `/api/v1/credentials/users/{userId}/reset-password` | Admin password reset (SUPER_ADMIN role only) |

---

## Response Wrappers

All responses use `ApiResponse<T>`:
```json
{ "success": true, "data": {...}, "message": null, "timestamp": "..." }
```

Paginated responses use `PagedResponse<T>`:
```json
{ "content": [...], "page": 0, "size": 20, "totalElements": 47, "totalPages": 3, "last": false }
```

---

## Security Architecture

- **Stateless** — no sessions, every request carries a JWT
- **CSRF disabled** — REST API
- Spring Boot validates JWT signature automatically via Keycloak's JWKS endpoint (configured in `application.yaml`)
- `@AuthenticationPrincipal Jwt jwt` — inject current token in any controller method
- `jwt.getSubject()` = Keycloak user UUID (the `sub` claim)
- `SUPER_ADMIN` role checked manually via `realm_access.roles` in JWT — see CredentialService

---

## OTP / Forgot Password Flow

1. `POST /api/auth/forgot-password/request-otp` — find user in Keycloak by email/mobile, generate 6-digit OTP, SHA-256 hash it, store in `otp_requests` table (5-min expiry, 5 max attempts)
2. `POST /api/auth/forgot-password/verify-otp` — validate hash, check expiry/attempts, return UUID verification token
3. `POST /api/auth/forgot-password/reset-password` — validate verification token (10-min reset window after verification), call Keycloak reset-password API

OTP table: `otp_requests` — single Flyway migration `V1__create_otp_requests.sql`

---

## Environment Variables Required

```
DB_URL, DB_USERNAME, DB_PASSWORD
KEYCLOAK_URL, KEYCLOAK_REALM
KEYCLOAK_ADMIN_CLIENT_ID, KEYCLOAK_ADMIN_CLIENT_SECRET
```

See `application-local.yaml` for local dev values (already set).

---

## What Is Coming Next (Planned Modules)

Based on `doc/module_boundaries.md` and `doc/database_notes.md`:

1. **`roles` module** — Role entity, `assign_role` table with scoped assignments (BRANCH / DESIGNATION / GLOBAL scope_type + scope_id)
2. **`applications` module** — Permission hierarchy: ApplicationConfig → ServiceConfig → ModuleConfig → Feature
3. **`menus` module** — Role-aware menu tree API (client apps call this to know what to render)
4. **`policies` module** — Password policy configuration pushed to Keycloak realm via Admin API
5. **`approvals` module** — Approval workflow (PENDING/APPROVED/REJECTED) for user/role changes
6. **Local `users` table** — Re-introduce the User entity with `keycloak_id` bridge column; sync status (PENDING_SYNC / ACTIVE / SYNC_FAILED)
7. **Notification service** — Real email/SMS integration (currently stub printing to stdout)

**Key future DB tables:** `users`, `roles`, `assign_role`, `application_config`, `service_config`, `module_config`, `feature`, `menu_role`, `password_policy`, `approval`, `branches`, `designations`

---

## Key Design Decisions

| Decision | Rationale |
|---|---|
| Keycloak-only for users currently | Simplest working state — avoids local user sync complexity early |
| SHA-256 OTP hashing | OTP is sensitive; never store plaintext |
| Admin token cached with 10-sec buffer | Avoid token expiry race conditions on concurrent requests |
| Mobile number as Keycloak attribute | No local user table yet; Keycloak attributes hold custom fields |
| No local session table | Keycloak manages sessions; UMS is stateless |
| Scoped role assignments | Roles mean different things in different branches/designations |

---

## Doc Files (Always Read Before Big Changes)

| File | Contents |
|---|---|
| `doc/backend_rules.md` | Coding rules: injection, DTOs, layering, naming |
| `doc/keycloak_flow.md` | Keycloak ↔ UMS boundary, user creation flow, JWT reading |
| `doc/module_boundaries.md` | What each module owns, cross-module communication rules |
| `doc/database_notes.md` | DB conventions, permission hierarchy, scoped role design |
