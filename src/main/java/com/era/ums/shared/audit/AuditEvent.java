package com.era.ums.shared.audit;

import com.era.ums.shared.enums.AuthEventType;

import java.time.Instant;

/**
 * Immutable event published to Spring's ApplicationEventPublisher.
 * All HTTP context (ip, userAgent, deviceId) is captured at publish time
 * in the request thread — before the event crosses to the async executor.
 */
public record AuditEvent(
        AuthEventType eventType,
        String username,
        String keycloakUserId,
        String clientId,
        String failureReason,
        String ipAddress,
        String userAgent,
        String deviceId,
        Instant occurredAt
) {}
