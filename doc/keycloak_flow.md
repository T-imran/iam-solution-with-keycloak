# Keycloak Integration Flow

> This file defines exactly what Keycloak does, what UMS does,
> where the boundary is, and how they talk to each other.
> When in doubt about who owns something: if it touches a session,
> token, or login page — Keycloak owns it. Everything else — UMS owns it.

---

## The Core Principle

**Keycloak is the identity provider. UMS is the access control system.**

They are not the same thing. They work together.

```
User clicks Login
      ↓
Keycloak Login Page (custom themed, hosted by Keycloak)
      ↓
Keycloak authenticates, issues JWT token
      ↓
Client app (App A, App B, or UMS back-office) receives JWT
      ↓
Client sends JWT in every API request header
      ↓
Spring Boot validates JWT signature against Keycloak's public key
      ↓
Spring Boot reads `sub` claim from JWT = Keycloak User UUID
      ↓
UMS looks up user in its own DB using keycloak_id = sub
      ↓
UMS applies its own permission checks (roles, scope, features)
```

---

## What Keycloak Owns (Do Not Rebuild These)

| Responsibility | How it works |
|---|---|
| Login page UI | Custom themed, but hosted and rendered by Keycloak |
| Password validation at login | Keycloak enforces the policy we configured via Admin API |
| MFA | Configured in Keycloak, we do not handle this |
| Session management | Keycloak manages token expiry, refresh tokens, logout |
| Social login / AD federation | Configured in Keycloak |
| JWT issuance and signing | Keycloak signs tokens with its private key |
| Single Sign-On across apps | Keycloak handles SSO — one login works across App A, App B, UMS |

---

## What UMS Owns

| Responsibility | How it works |
|---|---|
| Creating users | UMS creates user in its DB, then pushes to Keycloak via Admin API |
| Updating user profile | UMS updates its DB, syncs changes to Keycloak |
| Disabling users | UMS sets `isActive = false` in DB, disables in Keycloak via Admin API |
| Role definitions | Stored entirely in UMS DB — Keycloak has no knowledge of these |
| Feature/permission hierarchy | Stored entirely in UMS DB |
| Menu visibility per user | UMS computes this and exposes it via API |
| Password policy configuration | UMS stores the policy and applies it to Keycloak realm via Admin API |
| Audit logs | UMS records all access and change events |

---

## User Creation Flow (Step by Step)

This is the correct order. It never happens the other way around.

```
1. Admin submits CreateUserRequest to UMS API
2. UMS validates the request (required fields, duplicate check)
3. UMS saves the User to its PostgreSQL database (status: PENDING_SYNC)
4. UMS calls Keycloak Admin API to create the user in the Keycloak realm
5. Keycloak returns the new user's UUID
6. UMS stores that UUID as keycloak_id on the User record (status: ACTIVE)
7. UMS returns success response to the admin

If step 4 fails:
- UMS marks the user as SYNC_FAILED in the DB
- The admin sees an error but the user record exists in UMS
- A retry mechanism can attempt the sync again (implement later)
- The user cannot log in until sync succeeds (Keycloak does not know them yet)
```

---

## The JWT and How UMS Reads It

When a logged-in user calls a UMS API endpoint, they send their JWT in the header:
```
Authorization: Bearer <jwt_token>
```

Spring Boot (configured as an OAuth2 Resource Server) validates the token automatically.

The JWT contains a `sub` claim — this is the Keycloak-generated UUID for this user:
```json
{
  "sub": "a3f2c1d4-5678-4abc-9def-0123456789ab",
  "preferred_username": "ahmed.hasan",
  "email": "ahmed@bank.com",
  "realm_access": { "roles": ["..."] }
}
```

UMS reads the `sub` and looks up the user in its own database:
```java
// In CurrentUserResolver
String keycloakId = jwt.getSubject(); // reads "sub" claim
User user = userRepository.findByKeycloakId(keycloakId)
    .orElseThrow(() -> new UserNotFoundException("User not synced yet"));
```

This resolved `User` object is then used for all permission checks — not the Keycloak roles in the JWT.
**UMS's own role and permission model is the source of truth for what a user can do inside UMS.**

---

## Spring Boot Resource Server Configuration (Summary)

Spring Boot is configured as a stateless OAuth2 Resource Server:
- It does NOT manage sessions
- It validates the JWT on every request using Keycloak's public key (fetched from Keycloak's JWKS endpoint)
- Configuration is in `infrastructure/config/SecurityConfig.java`
- The JWKS URI is: `${keycloak.auth-server-url}/realms/${keycloak.realm}/protocol/openid-connect/certs`

---

## Keycloak Admin API Client

Location: `infrastructure/keycloak/KeycloakAdminClient.java`

This class is the only place in the codebase that talks to the Keycloak Admin API.
No other class imports or calls Keycloak Admin SDK directly.

Operations it will handle:
- `createUser(CreateUserRequest)` → returns Keycloak UUID
- `updateUser(keycloakId, UpdateUserRequest)`
- `disableUser(keycloakId)`
- `resetPassword(keycloakId, newPassword)`
- `applyPasswordPolicy(PolicyConfig)` (later)

---

## Keycloak Configuration (application.yml)

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          jwks-uri: ${KEYCLOAK_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/certs

keycloak:
  auth-server-url: ${KEYCLOAK_URL}
  realm: ${KEYCLOAK_REALM}
  admin:
    client-id: ${KEYCLOAK_ADMIN_CLIENT_ID}
    client-secret: ${KEYCLOAK_ADMIN_CLIENT_SECRET}
```

All values come from environment variables. No secrets in code or committed config files.