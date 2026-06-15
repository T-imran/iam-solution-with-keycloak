package com.era.ums.modules.auth.service;

import com.era.ums.modules.auth.domain.AuthAuditLog;
import com.era.ums.modules.auth.repository.AuthAuditLogRepository;
import com.era.ums.shared.enums.AuthEventType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class AuthAuditLogWriter {

    private final AuthAuditLogRepository repository;

    public AuthAuditLogWriter(AuthAuditLogRepository repository) {
        this.repository = repository;
    }

    // REQUIRES_NEW so the audit record commits even if the caller's transaction rolls back
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void write(AuthEventType eventType,
                      String username,
                      String keycloakUserId,
                      String clientId,
                      String ipAddress,
                      String userAgent,
                      String failureReason,
                      String deviceId) {
        try {
            repository.save(AuthAuditLog.builder()
                    .eventType(eventType)
                    .username(username)
                    .keycloakUserId(keycloakUserId)
                    .clientId(clientId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .failureReason(failureReason)
                    .deviceId(deviceId)
                    .build());
        } catch (Exception ex) {
            log.error("Failed to persist auth audit log [event={} username={}]: {}",
                    eventType, username, ex.getMessage(), ex);
        }
    }
}
