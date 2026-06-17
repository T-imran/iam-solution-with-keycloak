# Code Review Document — UMS Backend

**Project:** User Management System (UMS) Backend
**Stack:** Spring Boot 3.4.5 · Java 21 · Keycloak · PostgreSQL · Flyway
**Branch reviewed:** `ums-dev`
**Reviewed by:** Claude Code

---

## Table of Contents

1. [Architecture Overview](#1-architecture-overview)
2. [Security Review](#2-security-review)
3. [API Design](#3-api-design)
4. [Error Handling](#4-error-handling)
5. [Database & Migrations](#5-database--migrations)
6. [Notification Module](#6-notification-module)
7. [Test Coverage](#7-test-coverage)
8. [Code Quality](#8-code-quality)
9. [Keycloak Integration](#9-keycloak-integration)
10. [Priority Action Items](#10-priority-action-items)

---

## 1. Architecture Overview

### What the System Is

UMS is a Spring Boot middleware that sits between a custom IAM frontend and Keycloak. The custom frontend never calls Keycloak directly — all token issuance, user management, and role operations go through this API layer.

```
Custom Frontend  →  UMS Spring Boot (:8089)  →  Keycloak Admin API
                            ↑
                     PostgreSQL (OTP, audit, roles)
```

### Layer Separation

| Layer | Class pattern | Rule |
|---|---|---|
| Controller | `*Controller.java` | Delegates to service only. Never calls repository. |
| Service | `*Service.java` | Business logic, calls repository or Keycloak facade. |
| Repository | `*Repository.java` | JPA only. No logic. |
| Keycloak | `KeycloakAdminClient`, `KeycloakAuthClient` | Sole callers of Keycloak HTTP APIs. |

**Assessment:** Layering is enforced consistently. No controller-to-repository calls exist. No entity objects cross module boundaries — DTOs are used at all boundaries.

### What Is Built

| Module | Status | Notes |
|---|---|---|
| `auth` | Done | Login, refresh, logout, forgot-password OTP flow, current user, audit log |
| `users` | Done | CRUD via Keycloak Admin API |
| `credential` | Done | Admin password reset (SUPER_ADMIN only) |
| `otp` | Done | SHA-256 hashed OTP, 5-min expiry, 5-attempt limit |
| `auth_audit_log` | Done | All login/logout events stored with device ID, IP, user agent |
| `roles` | In Progress | BundleService, GroupService, RoleService, UserRoleService + controllers scaffolded |
| `notification` | Partial | Email works via JavaMailSender; SMS is stdout stub |
| `applications` | Not built | Planned permission hierarchy (app → service → module → feature) |
| `menus` | Not built | Planned role-aware menu tree API |
| `policies` | Not built | Planned password policy pushed to Keycloak realm |
| `approvals` | Not built | Planned approval workflow for user/role changes |
| Local `users` table | Deferred | User entity and UserRepository commented out; Keycloak-only mode |

### Known Design Decision: Keycloak-Only Users

There is currently no local `users` table. All user data lives in Keycloak. This is a deliberate, documented decision to reduce early complexity. Any module that needs to join user data with local tables (e.g. `assign_role` → user) will be blocked until the `users` table is reintroduced with a `keycloak_id` bridge column.

---

## 2. Security Review

### What Works Well

- **Stateless JWT.** No server-side sessions. Every request carries a JWT validated against Keycloak's JWKS endpoint (`/realms/{realm}/protocol/openid-connect/certs`). Spring Security is configured as a resource server.
- **CSRF disabled.** Correct for a stateless REST API with no session cookie.
- **Public routes are explicit and minimal.**
  ```
  /api/v1/auth/login
  /api/v1/auth/refresh
  /api/v1/auth/logout
  /api/v1/auth/reset-password
  /api/v1/auth/forgot-password/**
  /actuator/health
  /v3/api-docs/**
  /swagger-ui/**
  ```
  Everything else requires `authenticated()`.
- **OTP is SHA-256 hashed.** Plaintext OTPs are never stored in the database.
- **Admin token cached with 10-second safety buffer** before expiry to prevent race conditions on concurrent Keycloak Admin API calls.
- **Audit log is non-blocking.** `AuthAuditLogWriter` uses `@Transactional(propagation = REQUIRES_NEW)` — the audit write is in its own transaction and cannot roll back the caller. Audit failure is caught and logged without blocking the request.
- **New device notification is non-blocking.** Wrapped in try-catch with `log.warn` — notification failure is silent to the user.

### Critical Issue: `RoleValidator` String Mismatch

```java
// RoleValidator.java
private static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";
// ...
if (roles != null && roles.contains(ROLE_SUPER_ADMIN)) { return; }
```

Keycloak's `realm_access.roles` claim contains raw role names such as `SUPER_ADMIN`, **not** Spring Security-prefixed names like `ROLE_SUPER_ADMIN`. Unless the Keycloak realm role is literally named `ROLE_SUPER_ADMIN`, this check **always throws** — meaning real super admins are denied access. This is a silent security bug. Verify the exact role name in the Keycloak realm and fix the constant to match.

### High: `verifyTemporaryPassword()` Calls the Login Endpoint

```java
public boolean verifyTemporaryPassword(String username, String password) {
    try {
        login(username, password);   // ← calls Keycloak token endpoint
        ...
    }
}
```

Calling `login()` to verify a temporary password creates a real Keycloak session, emits a `LOGIN_SUCCESS` event in Keycloak's own audit log, and increments brute-force counters. This is the wrong approach. Keycloak's Admin API does not expose a dedicated credential-verify endpoint, but the correct solution is an app-signed short-lived JWT (HS256, `scope: PASSWORD_RESET` claim) issued at the reset-password step, verified locally — eliminating the Keycloak side effects. **Document this as a known limitation until fixed.**

### High: No Rate Limiting on Public Auth Endpoints

`/api/v1/auth/login`, `/api/v1/auth/forgot-password/request-otp`, and `/api/v1/auth/forgot-password/verify-otp` have no rate limiting at the Spring layer. Keycloak's brute-force protection covers the login endpoint only. The OTP endpoints are unprotected — an attacker can brute-force a 6-digit OTP (1,000,000 combinations) if the 5-attempt limit per request is the only defence. Consider `Bucket4j` or an upstream API gateway rate limit on these paths.

### High: No `@PreAuthorize` — Role Checks Are Manual

All role-based access control is currently done via `roleValidator.requireSuperAdmin()` in services, or left as `// TODO: @PreAuthorize(...)` comments. This is inconsistent:

- Some endpoints have manual checks.
- Some have only a TODO.
- `AuthAuditLogController` has no role check at all (intentionally deferred, but undocumented).

Before going to production, enable Spring Method Security (`@EnableMethodSecurity`) and standardize all role checks to `@PreAuthorize("hasRole('SUPER_ADMIN')")` on the controller methods.

### Medium: Swagger and Actuator Are Public

`/v3/api-docs/**`, `/swagger-ui/**`, and `/actuator/health` are in `permitAll`. Acceptable in development. In production, disable Swagger via `springdoc.api-docs.enabled=false` in the production profile, or protect it behind authentication.

### Medium: `X-Device-ID` Header Is Not Validated

Any string value is accepted as a device ID. There is no UUID format check. A malicious client could send an empty string `""` (which would be stored and compared as a device ID), or an arbitrarily crafted string. Add:
1. A UUID format validation (regex or `UUID.fromString()` with catch).
2. If blank after trim, treat as null (same as absent header).

### Note: Account Enumeration Prevention

`POST /api/auth/forgot-password/request-otp` returns `200 OK` for both known and unknown users. This is intentional and correctly documented in Swagger to prevent account enumeration. Do not change this.

---

## 3. API Design

**Total endpoints: 72 across 12 controllers · 7 public · 65 protected**

### 3.1 Public Endpoints (No Auth Required)

| Method | Path | Description |
|---|---|---|
| POST | `/api/v1/auth/login` | Login — returns tokens or `requiresPasswordReset: true` |
| POST | `/api/v1/auth/refresh` | Refresh access token via refresh token |
| POST | `/api/v1/auth/logout` | Revoke refresh token |
| POST | `/api/v1/auth/reset-password` | Change temporary password with old password verification |
| POST | `/api/v1/auth/forgot-password/request-otp` | Request OTP via email or mobile |
| POST | `/api/v1/auth/forgot-password/verify-otp` | Verify OTP, receive verification token |
| POST | `/api/v1/auth/forgot-password/reset-password` | Reset password with verification token |

### 3.2 Protected Endpoints (JWT Required)

#### Auth — `AuthController` · `ChangePasswordController` · `AuthAuditLogController`

| Method | Path | Description | Role Check |
|---|---|---|---|
| GET | `/api/v1/auth/me` | Current authenticated user info from JWT | Any valid JWT |
| POST | `/api/v1/auth/change-password` | Change password for the currently authenticated user | Any valid JWT |
| GET | `/api/v1/audit/auth` | Auth audit log — paginated, filterable by `eventType`, `username`, `fromDate`, `toDate` | Any valid JWT (TODO: restrict) |

#### Users — `UserController` · `UserRoleController`

| Method | Path | Description | Role Check |
|---|---|---|---|
| POST | `/api/v1/users` | Create new user in Keycloak | Any valid JWT |
| GET | `/api/v1/users` | List users — paginated; optional `search`, `username`, `email` filters | Any valid JWT |
| GET | `/api/v1/users/suggest-password` | Generate a secure suggested password | Any valid JWT |
| GET | `/api/v1/users/{userID}` | Get single user by Keycloak UUID | Any valid JWT |
| PATCH | `/api/v1/users/{userID}` | Partial update user (name, email, mobile, etc.) | Any valid JWT |
| PATCH | `/api/v1/users/{userID}/status` | Enable or disable user (`enabled: true/false`) | Any valid JWT |
| POST | `/api/v1/users/{userID}/roles` | Assign a role bundle directly to user | TODO: `USER_ROLE_ASSIGN` |
| GET | `/api/v1/users/{userID}/roles` | List all roles for user (direct + group-inherited) | TODO: `USER_ROLE_VIEW` |
| DELETE | `/api/v1/users/{userID}/roles/{roleName}` | Remove a direct role from user — requires `clientUuid` query param | TODO: `USER_ROLE_ASSIGN` |

#### Credentials — `CredentialController` · `BruteForceController`

| Method | Path | Description | Role Check |
|---|---|---|---|
| PUT | `/api/v1/credentials/users/{userId}/reset-password` | Admin password reset | SUPER_ADMIN only |
| GET | `/api/v1/credentials/users/{userId}/credentials` | List credential records for a user | Any valid JWT |
| GET | `/api/v1/credentials/brute-force/config` | Get realm brute-force protection configuration | Any valid JWT |
| PUT | `/api/v1/credentials/brute-force/config` | Update realm brute-force protection configuration | Any valid JWT |
| GET | `/api/v1/credentials/brute-force/users/{userId}/status` | Get brute-force lockout status for a specific user | Any valid JWT |
| DELETE | `/api/v1/credentials/brute-force/users/{userId}` | Clear brute-force lock for a specific user | Any valid JWT |
| DELETE | `/api/v1/credentials/brute-force/users` | Clear brute-force locks for ALL users | Any valid JWT |
| GET | `/api/v1/credentials/brute-force/users/locked` | List all currently locked users — paginated | Any valid JWT |

#### Roles — `RoleController` (permissions) · `BundleController` (role bundles)

| Method | Path | Description | Role Check |
|---|---|---|---|
| POST | `/api/v1/roles/clients/{clientUuid}/permissions` | Create a permission under a client | TODO: `PERMISSION_CREATE` |
| GET | `/api/v1/roles/clients/{clientUuid}/permissions` | List all permissions for a client — paginated | TODO: `PERMISSION_VIEW` |
| GET | `/api/v1/roles/clients/{clientUuid}/permissions/{name}` | Get a single permission by name | TODO: `PERMISSION_VIEW` |
| DELETE | `/api/v1/roles/clients/{clientUuid}/permissions/{name}` | Delete a permission | TODO: `PERMISSION_DELETE` |
| POST | `/api/v1/roles/clients/{clientUuid}/roles` | Create a role bundle under a client | TODO: `BUNDLE_CREATE` |
| GET | `/api/v1/roles/clients/{clientUuid}/roles` | List all role bundles for a client — paginated | TODO: `BUNDLE_VIEW` |
| GET | `/api/v1/roles/clients/{clientUuid}/roles/{name}` | Get a single role bundle by name | TODO: `BUNDLE_VIEW` |
| DELETE | `/api/v1/roles/clients/{clientUuid}/roles/{name}` | Delete a role bundle | TODO: `BUNDLE_DELETE` |
| POST | `/api/v1/roles/clients/{clientUuid}/roles/{name}/permissions` | Assign permissions to a role bundle | TODO: `BUNDLE_ASSIGN` |
| GET | `/api/v1/roles/clients/{clientUuid}/roles/{name}/permissions` | List permissions inside a role bundle | TODO: `BUNDLE_VIEW` |
| DELETE | `/api/v1/roles/clients/{clientUuid}/roles/{name}/permissions/{permissionName}` | Remove a permission from a role bundle | TODO: `BUNDLE_ASSIGN` |

#### Groups — `GroupController`

| Method | Path | Description | Role Check |
|---|---|---|---|
| POST | `/api/v1/groups` | Create a group | TODO: `GROUP_CREATE` |
| GET | `/api/v1/groups` | List all groups — paginated | TODO: `GROUP_VIEW` |
| GET | `/api/v1/groups/{groupId}` | Get a single group by ID | TODO: `GROUP_VIEW` |
| DELETE | `/api/v1/groups/{groupId}` | Delete a group | TODO: `GROUP_DELETE` |
| POST | `/api/v1/groups/{groupId}/roles` | Assign a role bundle to a group | TODO: `GROUP_ASSIGN_ROLE` |
| GET | `/api/v1/groups/{groupId}/roles` | List all roles assigned to a group | TODO: `GROUP_VIEW` |
| DELETE | `/api/v1/groups/{groupId}/roles/{roleName}` | Remove a role from a group — requires `clientUuid` query param | TODO: `GROUP_ASSIGN_ROLE` |
| GET | `/api/v1/groups/{groupId}/users` | List group members — paginated | TODO: `GROUP_VIEW` |
| POST | `/api/v1/groups/{groupId}/users` | Add a user to a group | TODO: `GROUP_MANAGE_MEMBERS` |
| DELETE | `/api/v1/groups/{groupId}/users/{userId}` | Remove a user from a group | TODO: `GROUP_MANAGE_MEMBERS` |

#### Sessions — `SessionController`

| Method | Path | Description | Role Check |
|---|---|---|---|
| GET | `/api/v1/sessions` | List active sessions for a client — paginated; optional `clientUuid` filter | TODO: `SESSION_VIEW` |
| GET | `/api/v1/sessions/users` | List active sessions for a specific user — requires `userId` query param | TODO: `SESSION_VIEW` |
| GET | `/api/v1/sessions/own` | List the current user's own active sessions — paginated | Any valid JWT |
| DELETE | `/api/v1/sessions/own/{sessionId}` | Terminate one of the current user's own sessions | Any valid JWT |
| DELETE | `/api/v1/sessions/{sessionId}` | Terminate any session by ID (admin) | TODO: `SESSION_TERMINATE` |
| DELETE | `/api/v1/sessions/users/{userId}` | Force-logout all sessions for a user | TODO: `SESSION_TERMINATE` |

#### Consents — `ConsentController`

| Method | Path | Description | Role Check |
|---|---|---|---|
| GET | `/api/v1/consents` | List all users with consents — paginated; optional `username`, `clientId` filters | Any valid JWT |
| GET | `/api/v1/users/{userId}/consents` | List consents granted by a specific user — paginated | Any valid JWT |
| GET | `/api/v1/clients/{clientId}/consents` | List users who have consented to a specific client — paginated | Any valid JWT |
| DELETE | `/api/v1/users/{userId}/consents/{clientId}` | Revoke a user's consent for a specific client | Any valid JWT |
| DELETE | `/api/v1/clients/{clientId}/consents` | Revoke ALL users' consents for a client | Any valid JWT |

### 3.3 What Works Well

- HTTP verbs are used correctly: `POST` for create, `GET` for read, `PATCH` for partial update, `DELETE` for remove/revoke.
- All responses follow `ApiResponse<T>` consistently with `success`, `data`, `message`, `timestamp`.
- Paginated responses use `PagedResponse<T>` with full metadata (`page`, `size`, `totalElements`, `totalPages`, `last`).
- Optional filters use `@RequestParam(required = false)` — no forced parameters on list endpoints.
- Swagger documentation is present with `@Operation`, `@Parameter`, `@ApiResponse` on all controllers via separate `*Docs` interfaces.

### 3.4 Concerns

**27 endpoints have no role check (marked TODO).**
All endpoints in the roles, groups, and session modules have `// TODO: @PreAuthorize(...)` comments with no enforcement. Until method security is wired up, **any authenticated user can create, delete, or modify roles, groups, and sessions**. This must be resolved before any environment beyond dev.

**`PATCH /api/v1/users/{userID}/status` now exists but may conflict with earlier `DELETE` usage.**
The agent found `PATCH /{userID}/status` already exists in `UserController`, which is the correct pattern. Verify there is no remaining `DELETE /{userID}` endpoint alongside it — having both creates ambiguity.

**Consent revoke-all `DELETE /api/v1/clients/{clientId}/consents` is destructive with no role guard.**
This single endpoint revokes consent for every user of a given client. It has no `@PreAuthorize` restriction. A mis-click from any authenticated user would log out and revoke consent for all users of that client. This endpoint must have a strict role guard (e.g. SUPER_ADMIN) before going to production.

**No `GET /api/v1/users/{userID}/audit`.**
There is a global audit log endpoint but no per-user audit trail. This is a common requirement for IAM admin UIs. Add it as a filter convenience on the existing `AuthAuditLogService`.

**`suggest-password` response should set `Cache-Control: no-store`.**
`GET /api/v1/users/suggest-password` generates a password on every call. Proxy or CDN caching could serve the same generated password to multiple users. Add `Cache-Control: no-store` to this response.

---

## 4. Error Handling

### Global Exception Handler Coverage

`GlobalExceptionHandler` handles the following:

| Exception | HTTP Status | Notes |
|---|---|---|
| `ResourceNotFoundException` | 404 | Resource not found |
| `DuplicateResourceException` | 409 | Conflict — duplicate entity |
| `AccessDeniedException` | 403 | No permission for operation |
| `InvalidCredentialsException` | 401 | Wrong credentials |
| `UserDisabledException` | 401 | Account disabled |
| `AccountTemporarilyLockedException` | 401 | Brute-force lockout |
| `KeycloakSyncException` | 502 | Upstream Keycloak failure |
| `IllegalArgumentException` | 400 | Bad input |
| `MethodArgumentNotValidException` | 400 | Bean validation failure |
| `Exception` (catch-all) | 500 | Generic server error |

The catch-all handler returns a generic message without leaking stack traces to the client. Internal errors are logged at `ERROR` level. This is correct.

### Missing Handler: `TemporaryPasswordRequiredException`

`TemporaryPasswordRequiredException` is thrown inside `AuthService.login()` and caught there. However, if it escapes via any other code path, it falls through to the generic `Exception` catch-all and returns `500`. Add an explicit handler:

```java
@ExceptionHandler(TemporaryPasswordRequiredException.class)
public ResponseEntity<ApiResponse<Void>> handleTemporaryPassword(TemporaryPasswordRequiredException ex) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(ApiResponse.error(ex.getMessage()));
}
```

### Missing Observability: Silent Audit Failures

`AuthAuditService.record()` catches all exceptions and logs at `ERROR` level. This is correct for not blocking user flow, but there is no metric or alert counter. If the audit database connection is lost, every login succeeds but nothing is audited — silently. Consider:
- Incrementing a Micrometer counter on audit failure.
- An `@Scheduled` health check that alerts if audit writes fail for more than N seconds.

### Error Response Correlation

`KeycloakSyncException` returns `502` with a generic message. The real Keycloak error is logged but no request ID or correlation ID is returned in the response body. Support teams cannot trace a specific failure from the client error alone. Add a `requestId` field to `ApiResponse<T>` using a request-scoped UUID set in an early filter.

---

## 5. Database & Migrations

### Migration Files

| Version | File | What It Does |
|---|---|---|
| V1 | `V1__create_otp_requests.sql` | Creates `otp_requests` table |
| V2 | `V2__create_auth_audit_log.sql` | Creates `auth_audit_log` table with indexes |
| V3 | `V3__add_device_id_to_auth_audit_log.sql` | Adds `device_id VARCHAR(255)` column + composite index |

V3 migration:
```sql
ALTER TABLE auth_audit_log ADD COLUMN device_id VARCHAR(255);
CREATE INDEX idx_audit_device ON auth_audit_log (keycloak_user_id, device_id);
```

### What Works Well

- Flyway is used correctly — no `spring.jpa.hibernate.ddl-auto: create` or `update` in any profile.
- Migration files are sequential and descriptively named.
- `auth_audit_log` has indexes on `username`, `keycloak_user_id`, `event_time DESC`, `event_type`, and the new `(keycloak_user_id, device_id)` composite index.

### Concerns

**V3 checksum conflict in existing dev environments.**
A different V3 migration was applied to some dev databases before the current file was created. Existing environments need manual repair:
```sql
DELETE FROM flyway_schema_history WHERE version = '3';
```
Then restart the app so Flyway re-runs the current V3. Document this step in the team's environment setup guide.

**Missing index on `otp_requests(identifier, request_method)`.**
The OTP verification query is:
```java
otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(...)
```
This runs on every OTP verification attempt. Without a composite index, it is a full table scan. Add a migration:
```sql
CREATE INDEX idx_otp_identifier_method ON otp_requests (identifier, request_method);
```

**No index on `otp_requests(expires_at)`.**
If a cleanup job is added later (clearing expired OTPs), it will need this index. Pre-emptively add it alongside the above.

**No `auth_audit_log` archival strategy.**
The audit log will grow unbounded. For a production deployment, define a retention policy (e.g. keep 90 days, archive the rest to object storage). Add a `@Scheduled` cleanup job or document that it will be handled at the infrastructure level.

---

## 6. Notification Module

### Current State

| Channel | Status |
|---|---|
| Email | Working via `JavaMailSender` |
| SMS | Stdout stub (`System.out.println`) |

### What Works Well

- `NotificationFactory` produces strongly-typed `NotificationMessage` objects. Callers never construct raw strings.
- `NotificationType` enum (`LOGIN_SUCCESS_EMAIL`, `OTP_EMAIL`, `NEW_DEVICE_LOGIN`, etc.) makes message type explicit.
- Email sending failure in `AuthService.login()` is caught and logged — never blocks login.

### Concerns

**Real SMTP credentials in `application-local.yaml`.**
```yaml
password: Adm!n@106607
```
Confirm this file is listed in `.gitignore`. Credentials in source-controlled files are a security incident even if the file is gitignored — they may appear in IDE history, backups, or accidental commits. Move to environment variable `${MAIL_PASSWORD}` even in the local file.

**SMS is stdout only.**
Any code path that expects SMS delivery currently produces only a console log. If OTP via SMS is a customer-facing feature, this must be replaced before launch. The `NotificationService` interface and `NotificationType` enum are already structured to support SMS — only the implementation is missing.

**No retry or queue for email delivery.**
`JavaMailSender.send()` throws a `MailException` if the SMTP server is unavailable. There is no retry mechanism. For production, consider wrapping mail sending in a queue (e.g. an in-memory queue with exponential backoff, or an external message broker) so transient SMTP failures do not result in lost OTP or notification emails.

---

## 7. Test Coverage

### Summary

Total tests: **92** (all unit tests, no integration tests)

| File | Tests | Coverage Focus |
|---|---|---|
| `AuthServiceTest` | 20 | Login success/failure, temp password, refresh, logout, reset password, new device notification |
| `AuthAuditLogServiceTest` | 6 | Pagination, sort order, field mapping, filters |
| `AuthControllerTest` | 7 | HTTP status codes, response body, delegation to service |
| `AuthAuditLogControllerTest` | 4 | 200 responses, filter pass-through, pagination metadata |
| `SessionServiceTest` | ~10 | Session management |
| Others (roles, credential, otp) | ~45 | Various |

### Test Pattern (Consistent Across All Files)

```java
@ExtendWith(MockitoExtension.class)
@DisplayName("ServiceName")
class ServiceNameTest {

    @Mock private Dependency dep;
    @InjectMocks private ServiceName service;

    @Nested @DisplayName("methodName")
    class MethodName {
        @BeforeEach void commonStubs() {
            lenient().when(dep.something()).thenReturn(value);
        }
        @Test @DisplayName("should ...") void testName() { ... }
    }
}
```

`lenient()` stubs in `@BeforeEach` avoid `UnnecessaryStubbingException` when not all tests in a nested class reach every stub path. `ArgumentCaptor<Pageable>` is used in service tests to verify page number, size, and sort order at the repository boundary.

### Coverage Gaps

| Area | Gap | Risk |
|---|---|---|
| `OtpService` | No tests | **Critical** — OTP hashing, expiry, attempt counting, verification token are untested |
| `KeycloakAdminClient` | No tests | All HTTP calls to Keycloak Admin API are untested |
| `KeycloakAuthClient` | No tests | Token parsing and JWT reading are untested |
| `AuthAuditService` | No tests | Device ID extraction, IP resolution, JWT claim parsing untested |
| `NotificationFactory` | No tests | Email message content and format untested |
| `UserLoginValidationService` | No tests | Login failure reason classification untested |
| `TokenResourceAccessService` | No tests | JWT Base64 decoding and `resource_access` claim parsing untested |
| Integration tests | None | No test runs against a real DB or Keycloak |

**The highest-risk untested area is `OtpService`.** It contains security-critical logic:
- SHA-256 OTP hashing
- 5-minute expiry window
- 5-attempt lockout
- Verification token generation and validation

A single off-by-one error in expiry calculation or attempt counting directly affects account recovery security.

### Recommendations

1. Write `OtpServiceTest` next — cover: OTP generated correctly, expired OTP rejected, 5th attempt accepted, 6th attempt rejected, verification token expires after 10 minutes.
2. Write `TokenResourceAccessServiceTest` — verify `resource_access.{clientId}.roles` parsing for valid, missing, and empty cases.
3. Write `AuthAuditServiceTest` — verify IP resolution from `X-Forwarded-For`, device ID truncation at 255 chars, JWT claim extraction from a known Base64-encoded payload.

---

## 8. Code Quality

### What Works Well

- **Constructor injection** is used everywhere. Zero `@Autowired` field injections found.
- **Controllers are thin.** Every controller method is 3–5 lines: validate, delegate, wrap response.
- **Consistent response wrapping.** `ApiResponse.success(data)` and `ApiResponse.error(message)` are used uniformly.
- **Lombok used appropriately.** `@Getter`, `@Builder`, `@Slf4j`, `@RequiredArgsConstructor` reduce boilerplate without hiding logic.
- **Module boundaries respected.** No module imports another module's repository.
- **No commented-out code in active classes** (the commented-out `User` entity is a documented, intentional deferral in the local user table).

### Concerns

**`groupId: com.x` in `pom.xml`.**
```xml
<groupId>com.x</groupId>
```
This is a placeholder from project scaffolding. It should be `com.era` or `com.erainfotechbd`. This does not affect runtime but is incorrect in any artifact repository and causes confusion in dependency reports.

**Manual JSON parsing in `AuthAuditService.extractClaimFromJwt()`.**
```java
private String extractJsonStringValue(String json, String key) {
    String searchKey = "\"" + key + "\":\"";
    int idx = json.indexOf(searchKey);
    ...
}
```
This parses the JWT payload by string search. It works for simple string claims but will fail for:
- Claims with numeric or boolean values (`"exp": 1234567890`).
- Claims where the value contains an escaped quote.
- Claims where the key appears inside a value string.

Replace with `ObjectMapper` (already on classpath via Spring Boot's Jackson auto-configuration):
```java
@SuppressWarnings("unchecked")
private String extractClaimFromJwt(String token, String claim) {
    try {
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        Map<String, Object> claims = objectMapper.readValue(payload, Map.class);
        Object value = claims.get(claim);
        return value != null ? value.toString() : null;
    } catch (Exception e) {
        return null;
    }
}
```

**`AuthAuditLogService` may retain a stale `RoleValidator` import.**
After removing `roleValidator.requireSuperAdmin()` in this session, verify the `import` statement was also removed from `AuthAuditLogService.java`. A stale import will not cause a compilation error but indicates dead code.

**`UserLoginValidationService.validateUserStatus()` makes a Keycloak Admin API call on every login failure.**
On authentication failure, a second HTTP call goes to Keycloak to fetch the user and determine the failure reason (disabled, locked, bad credentials). For high-traffic authentication scenarios, this doubles the Keycloak call count on every failed attempt. Consider caching the status lookup briefly (e.g. 5 seconds via Caffeine) for the same username to absorb burst failures.

**No `@Validated` on request DTOs in some controllers.**
Bean validation (`@NotBlank`, `@NotNull`) annotations on DTO fields are only enforced if the controller method parameter is annotated with `@Valid` or `@Validated`. Verify all controller methods that accept a request body have one of these annotations.

---

## 9. Keycloak Integration

### Boundary Classes

| Class | Responsibility |
|---|---|
| `KeycloakAdminClient` | ONLY class that calls Keycloak Admin API HTTP endpoints |
| `KeycloakAuthClient` | Token endpoint calls (login, refresh, logout, credential verify) |
| `KeycloakSyncService` | Facade over `KeycloakAdminClient` — add methods here, delegate down |
| `KeycloakProperties` | `@ConfigurationProperties` binding for Keycloak URL, realm, client ID/secret |
| `KeycloakEndpoints` | URL builder utility — centralizes all endpoint URL construction |
| `TokenResourceAccessService` | Decodes JWT Base64 payload, checks `resource_access.{clientId}.roles` |

### Admin Token Caching

Admin token is cached with a 10-second safety buffer before expiry:
```java
if (cachedToken != null && tokenExpiresAt.isAfter(Instant.now().plusSeconds(10))) {
    return cachedToken;
}
```
This prevents expiry race conditions under concurrent Keycloak Admin API calls. No action needed.

### JWT Reading Pattern

Controllers inject `@AuthenticationPrincipal Jwt jwt`. Spring Security validates the signature automatically via JWKS. Services that need the current user read:
- `jwt.getSubject()` → Keycloak user UUID (the `sub` claim)
- `jwt.getClaimAsStringList("realm_access.roles")` → realm roles (used by `RoleValidator`)
- `jwt.getClaimAsMap("resource_access")` → client-specific roles (used by `TokenResourceAccessService`)

### Mobile Number Storage

Mobile number is stored as a Keycloak user attribute (`attributes.mobileNumber`). This is correct for the current Keycloak-only mode. When the local `users` table is introduced, mobile number should be migrated to a local column and the Keycloak attribute kept in sync.

### Missing: Keycloak Event Listener

UMS currently has no listener for Keycloak events (user locked, password changed externally, session revoked). If Keycloak is configured for brute-force protection and locks an account, UMS is not notified in real time — the UMS audit log will only capture events that flow through UMS. This is a documented gap, not a bug.

---

## 10. Priority Action Items

| Priority | Category | Item |
|---|---|---|
| **Critical** | Security | Fix `RoleValidator.ROLE_SUPER_ADMIN` constant — verify against actual Keycloak role name; current value causes real admins to be denied access |
| **Critical** | Testing | Write `OtpServiceTest` — covers OTP hashing, expiry, attempt counting, verification token |
| **High** | Security | Add rate limiting to public auth endpoints (`/login`, `/request-otp`, `/verify-otp`) |
| **High** | Security | Replace `verifyTemporaryPassword()` login-based approach with app-signed JWT; document current side effects |
| **High** | Security | Enable `@EnableMethodSecurity` and replace manual `roleValidator.requireSuperAdmin()` calls with `@PreAuthorize` |
| **Medium** | Build | Fix `groupId: com.x` in `pom.xml` |
| **Medium** | Database | Add composite index on `otp_requests(identifier, request_method)` in a new Flyway migration |
| **Medium** | Database | Add index on `otp_requests(expires_at)` |
| **Medium** | Security | Move SMTP password out of `application-local.yaml` into environment variable |
| **Medium** | Error handling | Add explicit `GlobalExceptionHandler` entry for `TemporaryPasswordRequiredException` returning 401 |
| **Medium** | Code quality | Replace manual JWT payload string parsing in `AuthAuditService` with `ObjectMapper` |
| **Medium** | Testing | Write `TokenResourceAccessServiceTest` |
| **Medium** | Testing | Write `AuthAuditServiceTest` |
| **Low** | Security | Disable Swagger in production profile (`springdoc.api-docs.enabled=false`) |
| **Low** | API design | Add UUID format validation for `X-Device-ID` header; treat blank as null |
| **Low** | API design | Clarify `DELETE /api/v1/users/{id}` behaviour in Swagger — this is a soft disable, not a hard delete |
| **Low** | Observability | Add Micrometer counter on audit write failure so silent failures can be alerted |
| **Low** | Observability | Add `requestId` correlation field to `ApiResponse<T>` for tracing Keycloak 502 errors |
| **Low** | Performance | Consider short-lived cache (5s) on `validateUserStatus()` Keycloak call to reduce load on repeated failed login attempts |

---

*This review covers the codebase state on branch `ums-dev`. Modules not yet built (`applications`, `menus`, `policies`, `approvals`) are out of scope. Review should be re-run after each planned module is implemented.*
