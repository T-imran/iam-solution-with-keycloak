package com.era.ums.modules.sessions.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * Session data returned to the UMS frontend.
 * Derived from KeycloakSessionRepresentation — never expose
 * Keycloak's internal representation directly to the API surface.
 */
@Getter
@Builder
public class SessionResponse {

    private String sessionId;
    private String userId;    // userId from Keycloak — who owns this session
    private String username;
    private String ipAddress;
    private Instant startedAt;    // converted from Keycloak epoch millis
    private Instant lastAccessAt; // converted from Keycloak epoch millis
    private Long durationSeconds; // derived: now - startedAt
}

