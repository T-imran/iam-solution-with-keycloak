package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAuthClient;
import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.modules.auth.dto.ChangePasswordRequest;
import org.springframework.stereotype.Service;

@Service
public class ChangePasswordService {

    private final KeycloakAuthClient keycloakAuthClient;
    private final KeycloakSyncService keycloakSyncService;

    public ChangePasswordService(KeycloakAuthClient keycloakAuthClient,
                                 KeycloakSyncService keycloakSyncService) {
        this.keycloakAuthClient = keycloakAuthClient;
        this.keycloakSyncService = keycloakSyncService;
    }

    public void changePassword(String keycloakId, String username, ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("New password and confirm password do not match");
        }

        // 1) Validate the current password via the direct login API (temporary approach).
        //    The issued token is discarded — we only care that the credentials are accepted.
        //    Throws InvalidCredentialsException if the current password is wrong.
        keycloakAuthClient.login(username, request.getCurrentPassword());

        // 2) Apply the new password via the Admin API (permanent, not temporary).
        keycloakSyncService.resetUserPassword(keycloakId, request.getNewPassword(), false);
    }
}
