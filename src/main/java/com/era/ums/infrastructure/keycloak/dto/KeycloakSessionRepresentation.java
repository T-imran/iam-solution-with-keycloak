package com.era.ums.infrastructure.keycloak.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

/**
 * Represents a session object returned by the Keycloak Admin API.
 * Keycloak returns many fields — we only map what the UMS needs.
 *
 * Sample Keycloak response:
 * {
 *   "id": "session-uuid",
 *   "username": "ahmed",
 *   "userId": "keycloak-user-uuid",
 *   "ipAddress": "192.168.1.1",
 *   "start": 1700000000000,
 *   "lastAccess": 1700003600000,
 *   "clients": { "client-id": "ums-backend" }
 * }
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class KeycloakSessionRepresentation {

    private String id;
    private String username;
    private String userId;        // keycloakId of the user who owns this session
    private String ipAddress;
    private Long start;           // session start time as epoch milliseconds
    private Long lastAccess;      // last activity time as epoch milliseconds
}