package com.era.ums.shared.audit;

import com.era.ums.shared.enums.AuthEventType;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * The single entry point for publishing audit events from any module.
 *
 * HTTP context (IP address, User-Agent, Device-ID) is captured here,
 * in the request thread, before the event is handed off to the async executor.
 * Callers never touch HttpServletRequest directly.
 *
 * Usage from any service:
 *   auditEventPublisher.publish(AuthEventType.LOGIN_SUCCESS, username, userId, clientId);
 *   auditEventPublisher.publish(AuthEventType.LOGIN_FAILED, username, null, clientId, "WRONG_PASSWORD");
 */
@Slf4j
@Component
public class AuditEventPublisher {

    private final ApplicationEventPublisher eventPublisher;
    private final HttpServletRequest request;

    public AuditEventPublisher(ApplicationEventPublisher eventPublisher, HttpServletRequest request) {
        this.eventPublisher = eventPublisher;
        this.request = request;
    }

    public void publish(AuthEventType eventType, String username, String keycloakUserId, String clientId) {
        publish(eventType, username, keycloakUserId, clientId, null);
    }

    public void publish(AuthEventType eventType,
                        String username,
                        String keycloakUserId,
                        String clientId,
                        String failureReason) {
        AuditEvent event = new AuditEvent(
                eventType,
                username,
                keycloakUserId,
                clientId,
                failureReason,
                resolveClientIp(),
                safeHeader("User-Agent", 500),
                safeHeader("X-Device-ID", 255),
                Instant.now()
        );
        eventPublisher.publishEvent(event);
    }

    private String resolveClientIp() {
        try {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception ex) {
            log.debug("Could not resolve client IP: {}", ex.getMessage());
            return null;
        }
    }

    private String safeHeader(String headerName, int maxLength) {
        try {
            String value = request.getHeader(headerName);
            if (value == null) return null;
            return value.length() <= maxLength ? value : value.substring(0, maxLength);
        } catch (Exception ex) {
            return null;
        }
    }
}
