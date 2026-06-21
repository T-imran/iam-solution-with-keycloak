package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAuthClient;
import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakSessionRepresentation;
import com.era.ums.modules.auth.dto.ChangePasswordRequest;
import com.era.ums.shared.audit.AuditEventPublisher;
import com.era.ums.shared.enums.AuthEventType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class ChangePasswordService {

    private final KeycloakAuthClient keycloakAuthClient;
    private final KeycloakSyncService keycloakSyncService;
    private final AuditEventPublisher auditEventPublisher;

    public ChangePasswordService(KeycloakAuthClient keycloakAuthClient,
                                 KeycloakSyncService keycloakSyncService,
                                 AuditEventPublisher auditEventPublisher) {
        this.keycloakAuthClient = keycloakAuthClient;
        this.keycloakSyncService = keycloakSyncService;
        this.auditEventPublisher = auditEventPublisher;
    }

    public void changePassword(String keycloakId, String username, String currentSessionId,
                               ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("New password and confirm password do not match");
        }

        if (request.getNewPassword().equals(request.getCurrentPassword())) {
            throw new IllegalArgumentException("New password must be different from the current password");
        }

        // 1) Validate the current password. verifyCurrentPassword is a pure credential
        //    check (token discarded) that throws InvalidCredentialsException with the
        //    context-appropriate message "Current password is incorrect" — unlike login(),
        //    which returns the generic "Invalid user credentials".
        keycloakAuthClient.verifyCurrentPassword(username, request.getCurrentPassword());

        // 2) Apply the new password via the Admin API (permanent, not temporary).
        keycloakSyncService.resetUserPassword(keycloakId, request.getNewPassword(), false);

        // 3) Record the successful self-service password change (no clientId for this endpoint).
        auditEventPublisher.publish(AuthEventType.PASSWORD_CHANGED, username, keycloakId, null);

        // 4) Terminate every OTHER session so old tokens can't keep working, while keeping
        //    the current session alive (the user just re-verified their password here).
        //    Best-effort: the password is already changed, so a logout hiccup must not fail the request.
        terminateOtherSessions(keycloakId, currentSessionId);
    }

    /**
     * Logs out all of the user's Keycloak sessions except the one identified by
     * {@code currentSessionId} (the JWT 'sid'). Other sessions' refresh tokens are
     * revoked immediately; their already-issued access tokens expire on their own.
     */
    private void terminateOtherSessions(String keycloakId, String currentSessionId) {
        try {
            List<KeycloakSessionRepresentation> sessions = keycloakSyncService.listUserSessions(keycloakId);
            for (KeycloakSessionRepresentation session : sessions) {
                if (!Objects.equals(session.getId(), currentSessionId)) {
                    keycloakSyncService.terminateSession(session.getId());
                }
            }
        } catch (Exception ex) {
            log.warn("Failed to terminate other sessions for user {} after password change: {}",
                    keycloakId, ex.getMessage());
        }
    }
}
