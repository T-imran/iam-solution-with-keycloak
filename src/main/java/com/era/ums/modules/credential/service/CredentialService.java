package com.era.ums.modules.credential.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.modules.credential.dto.ResetPasswordRequest;
import com.era.ums.modules.credential.dto.ResetPasswordResponse;
import com.era.ums.shared.exception.AccessDeniedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;

@Slf4j
@Service
public class CredentialService {

    private static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";

    private final KeycloakSyncService keycloakSyncService;

    public CredentialService(KeycloakSyncService keycloakSyncService) {
        this.keycloakSyncService = keycloakSyncService;
    }

    public ResetPasswordResponse resetUserPassword(String keycloakId, ResetPasswordRequest request) {
        validateSuperAdmin();

        log.info("Resetting password for keycloakId: {}", keycloakId);
        keycloakSyncService.resetPassword(keycloakId, request.getPassword(), request.isTemporary());

        String message = request.isTemporary()
                ? "Temporary password set. User must change password on next login."
                : "Password reset successfully.";

        log.info("Password reset completed for keycloakId: {}", keycloakId);
        return new ResetPasswordResponse(message, request.isTemporary());
    }

    private void validateSuperAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException("Unauthenticated request");
        }

        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null) {
            Collection<?> roles = (Collection<?>) realmAccess.get("roles");
            if (roles != null && roles.contains(ROLE_SUPER_ADMIN)) {
                return;
            }
        }

        throw new AccessDeniedException("Only SUPER_ADMIN can reset user passwords");
    }
}