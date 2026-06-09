package com.era.ums.modules.credential.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.modules.credential.dto.ResetPasswordRequest;
import com.era.ums.modules.credential.dto.ResetPasswordResponse;
import com.era.ums.shared.auth.RoleValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CredentialService {

    private final KeycloakSyncService keycloakSyncService;
    private final RoleValidator roleValidator;

    public CredentialService(KeycloakSyncService keycloakSyncService, RoleValidator roleValidator) {
        this.keycloakSyncService = keycloakSyncService;
        this.roleValidator = roleValidator;
    }

    public ResetPasswordResponse resetUserPassword(String keycloakId, ResetPasswordRequest request) {
        roleValidator.requireSuperAdmin();

        log.info("Resetting password for keycloakId: {}", keycloakId);
        keycloakSyncService.resetPassword(keycloakId, request.getPassword(), request.isTemporary());

        String message = request.isTemporary()
                ? "Temporary password set. User must change password on next login."
                : "Password reset successfully.";

        log.info("Password reset completed for keycloakId: {}", keycloakId);
        return new ResetPasswordResponse(message, request.isTemporary());
    }

}