package com.era.ums.infrastructure.keycloak;

import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KeycloakSyncService {

    /**
     * Facade over KeycloakAdminClient.
     * Centralizes sync operations so retry logic, event publishing,
     * or circuit breaking can be added here without touching UserService.
     */

    private final KeycloakAdminClient keycloakAdminClient;

    public KeycloakSyncService(KeycloakAdminClient keycloakAdminClient) {
        this.keycloakAdminClient = keycloakAdminClient;
    }

    public String createUser(CreateUserRequest request) {
        return keycloakAdminClient.createUser(request);
    }

    public List<KeycloakUserRepresentation> listUsers() {
        return keycloakAdminClient.listUsers();
    }

    public KeycloakUserRepresentation getUser(String keycloakId) {
        return keycloakAdminClient.getUser(keycloakId);
    }

    public void updateUser(String keycloakId, UpdateUserRequest request) {
        keycloakAdminClient.updateUser(keycloakId, request);
    }

    public void disableUser(String keycloakId) {
        keycloakAdminClient.disableUser(keycloakId);
    }

    public void resetPassword(String keycloakId, String newPassword, boolean temporary) {
        keycloakAdminClient.resetPassword(keycloakId, newPassword, temporary);
    }
}
