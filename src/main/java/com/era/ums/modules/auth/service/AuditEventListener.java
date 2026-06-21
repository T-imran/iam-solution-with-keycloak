package com.era.ums.modules.auth.service;

import com.era.ums.shared.audit.AuditEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Listens for AuditEvent and persists it to auth_audit_log asynchronously.
 * Runs on the "auditAsyncExecutor" thread pool — never blocks the request thread.
 * Exceptions are caught here so a DB failure never surfaces to the caller.
 */
@Slf4j
@Component
public class AuditEventListener {

    private final AuthAuditLogWriter writer;

    public AuditEventListener(AuthAuditLogWriter writer) {
        this.writer = writer;
    }

    @Async("auditAsyncExecutor")
    @EventListener
    public void onAuditEvent(AuditEvent event) {
        try {
            writer.write(
                    event.eventType(),
                    event.username(),
                    event.keycloakUserId(),
                    event.clientId(),
                    event.ipAddress(),
                    event.userAgent(),
                    event.failureReason(),
                    event.deviceId()
            );
        } catch (Exception ex) {
            log.error("Async audit write failed [event={} username={}]: {}",
                    event.eventType(), event.username(), ex.getMessage());
        }
    }
}
