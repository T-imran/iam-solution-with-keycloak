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


    public List<KeycloakUserRepresentation> listUsers(String search,
                                                      String username,
                                                      String email,
                                                      int page,
                                                      int size) {
        return keycloakAdminClient.listUsers(search, username, email, page, size);
    }

    public int getUserCount(String search, String username, String email) {
        return keycloakAdminClient.getUserCount(search, username, email);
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

    public boolean existsByUsername(String username) {
        return keycloakAdminClient.existsByUsername(username);
    }

    public boolean existsByEmail(String email) {
        return keycloakAdminClient.existsByEmail(email);
    }

    public boolean existsByMobileNumber(String mobileNumber) {
        return keycloakAdminClient.existsByMobileNumber(mobileNumber);
    }

    public void resetPassword(String keycloakId, String newPassword, boolean temporary) {
        keycloakAdminClient.resetPassword(keycloakId, newPassword, temporary);
    }
}
