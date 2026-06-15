package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAdminClient;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.auth.dto.LoginFailureReason;
import com.era.ums.shared.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class UserLoginValidationService {

    private final KeycloakAdminClient keycloakAdminClient;

    public UserLoginValidationService(KeycloakAdminClient keycloakAdminClient) {
        this.keycloakAdminClient = keycloakAdminClient;
    }

    /**
     * Called after Keycloak's token endpoint rejects a login attempt.
     * Diagnoses the reason by inspecting account state and brute-force status
     * via the Keycloak Admin API.
     *
     * Never reveals whether a username exists — unknown users return INVALID_CREDENTIALS.
     */
    public LoginFailureReason validateUserStatus(String username) {
        KeycloakUserRepresentation user;
        try {
            user = keycloakAdminClient.getUserByUsername(username);
        } catch (ResourceNotFoundException ex) {
            return LoginFailureReason.INVALID_CREDENTIALS;
        }

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            return LoginFailureReason.USER_DISABLED;
        }

        try {
            Map<String, Object> bruteForceStatus = keycloakAdminClient.getBruteForceStatus(user.getId());
            if (Boolean.TRUE.equals(bruteForceStatus.get("disabled"))) {
                return LoginFailureReason.ACCOUNT_TEMPORARILY_LOCKED;
            }
        } catch (Exception ex) {
            // Brute-force API failure must not block login diagnosis — fall through
            log.warn("Could not fetch brute-force status for user '{}': {}", username, ex.getMessage());
        }

        return LoginFailureReason.INVALID_CREDENTIALS;
    }
}
