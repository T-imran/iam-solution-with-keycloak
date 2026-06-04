package com.era.ums.modules.credentialmanagement.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.modules.credentialmanagement.dto.ResetPasswordRequest;
import com.era.ums.modules.credentialmanagement.dto.ResetPasswordResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Service
public class CredentialManagementService {

    private static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";

    private final KeycloakSyncService keycloakSyncService;

    public CredentialManagementService(KeycloakSyncService keycloakSyncService) {
        this.keycloakSyncService = keycloakSyncService;
    }

    public ResetPasswordResponse resetUserPassword(String keycloakId, ResetPasswordRequest request) {
        validateSuperAdmin();

        keycloakSyncService.resetPassword(keycloakId, request.getPassword(), request.isTemporary());

        String message = request.isTemporary()
                ? "Temporary password set. User must change password on next login."
                : "Password reset successfully.";

        return new ResetPasswordResponse(message, request.isTemporary());
    }

    private void validateSuperAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException("Unauthenticated request");
        }

        // Check realm_access.roles
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null) {
            Collection<?> roles = (Collection<?>) realmAccess.get("roles");
            if (roles != null && roles.contains(ROLE_SUPER_ADMIN)) {
                return;
            }
        }

        // Check resource_access.ums-admin.roles
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        if (resourceAccess != null) {
            Map<String, Object> umsAdmin = (Map<String, Object>) resourceAccess.get("ums-admin");
            if (umsAdmin != null) {
                Collection<?> roles = (Collection<?>) umsAdmin.get("roles");
                if (roles != null && roles.contains(ROLE_SUPER_ADMIN)) {
                    return;
                }
            }
        }

        throw new AccessDeniedException("Only SUPER_ADMIN can reset user passwords");
    }
}