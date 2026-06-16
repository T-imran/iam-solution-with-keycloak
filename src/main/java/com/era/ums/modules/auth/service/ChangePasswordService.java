package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAuthClient;
import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.modules.auth.dto.ChangePasswordRequest;
import com.era.ums.shared.enums.AuthEventType;
import org.springframework.stereotype.Service;

@Service
public class ChangePasswordService {

    private final KeycloakAuthClient keycloakAuthClient;
    private final KeycloakSyncService keycloakSyncService;
    private final AuthAuditService authAuditService;

    public ChangePasswordService(KeycloakAuthClient keycloakAuthClient,
                                 KeycloakSyncService keycloakSyncService,
                                 AuthAuditService authAuditService) {
        this.keycloakAuthClient = keycloakAuthClient;
        this.keycloakSyncService = keycloakSyncService;
        this.authAuditService = authAuditService;
    }

    public void changePassword(String keycloakId, String username, ChangePasswordRequest request) {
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
        authAuditService.record(AuthEventType.PASSWORD_CHANGED, username, keycloakId, null);
    }
}
