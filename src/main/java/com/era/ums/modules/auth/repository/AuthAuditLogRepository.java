package com.era.ums.modules.auth.repository;

import com.era.ums.modules.auth.domain.AuthAuditLog;
import com.era.ums.shared.enums.AuthEventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface AuthAuditLogRepository extends JpaRepository<AuthAuditLog, UUID>,
        JpaSpecificationExecutor<AuthAuditLog> {

    boolean existsByKeycloakUserIdAndEventTypeAndDeviceId(
            String keycloakUserId, AuthEventType eventType, String deviceId);
}
