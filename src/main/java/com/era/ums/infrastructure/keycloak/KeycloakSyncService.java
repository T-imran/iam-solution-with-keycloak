package com.era.ums.infrastructure.keycloak;

import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakConsentRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakGroupRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakSessionRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.infrastructure.keycloak.dto.*;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import com.era.ums.shared.enums.OtpRequestMethod;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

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

    public Optional<KeycloakUserRepresentation> findUserByIdentifier(String identifier, OtpRequestMethod requestMethod) {
        return keycloakAdminClient.findUserByIdentifier(identifier, requestMethod);
    }

    public void updateUser(String keycloakId, UpdateUserRequest request) {
        keycloakAdminClient.updateUser(keycloakId, request);
    }

    public void disableUser(String keycloakId) {
        keycloakAdminClient.disableUser(keycloakId);
    }

    public void resetUserPassword(String keycloakId, String newPassword, boolean temporary) {
        keycloakAdminClient.resetUserPassword(keycloakId, newPassword, temporary);
    }

    public void clearUpdatePasswordRequiredAction(String keycloakId) {
        keycloakAdminClient.clearUpdatePasswordRequiredAction(keycloakId);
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

    public void updateUserStatus(String keycloakId, boolean enabled) {
        keycloakAdminClient.updateUserStatus(keycloakId, enabled);
    }

    public List<KeycloakSessionRepresentation> listClientSessions(String clientUuid,
                                                                  int page,
                                                                  int size) {
        return keycloakAdminClient.listClientSessions(clientUuid, page, size);
    }

    public int getClientSessionCount(String clientUuid) {
        return keycloakAdminClient.getClientSessionCount(clientUuid);
    }

    public List<KeycloakSessionRepresentation> listUserSessions(String keycloakId) {
        return keycloakAdminClient.listUserSessions(keycloakId);
    }

    public void terminateSession(String sessionId) {
        keycloakAdminClient.terminateSession(sessionId);
    }

    public void terminateAllUserSessions(String keycloakId) {
        keycloakAdminClient.terminateAllUserSessions(keycloakId);
    }

    public java.util.Map<String, Object> getBruteForceConfig() {
        return keycloakAdminClient.getBruteForceConfig();
    }

    public void updateBruteForceConfig(java.util.Map<String, Object> config) {
        keycloakAdminClient.updateBruteForceConfig(config);
    }

    public java.util.Map<String, Object> getUserBruteForceStatus(String userId) {
        return keycloakAdminClient.getUserBruteForceStatus(userId);
    }

    public void clearUserBruteForce(String userId) {
        keycloakAdminClient.clearUserBruteForce(userId);
    }

    public void clearAllBruteForce() {
        keycloakAdminClient.clearAllBruteForce();
    }

    public java.util.List<KeycloakUserRepresentation> listAllUsers() {
        return keycloakAdminClient.listUsers();
    }

    public List<KeycloakConsentRepresentation> getUserConsents(String userId) {
        return keycloakAdminClient.getUserConsents(userId);
    }

    public void revokeUserConsent(String userId, String clientId) {
        keycloakAdminClient.revokeUserConsent(userId, clientId);
    }

    public List<KeycloakClientRepresentation> listClients() {
        return keycloakAdminClient.listClients();
    }


    public void createClientRole(String clientUuid, String name, String description) {
        keycloakAdminClient.createClientRole(clientUuid, name, description);
    }

    public List<KeycloakRoleRepresentation> listClientRoles(String clientUuid) {
        return keycloakAdminClient.listClientRoles(clientUuid);
    }

    public KeycloakRoleRepresentation getClientRole(String clientUuid, String roleName) {
        return keycloakAdminClient.getClientRole(clientUuid, roleName);
    }

    public void deleteClientRole(String clientUuid, String roleName) {
        keycloakAdminClient.deleteClientRole(clientUuid, roleName);
    }

    public void createBundleRole(String clientUuid, String name, String description) {
        keycloakAdminClient.createBundleRole(clientUuid, name, description);
    }

    public void addRoleComposites(String clientUuid,
                                  String bundleName,
                                  List<KeycloakRoleRepresentation> permissions) {
        keycloakAdminClient.addRoleComposites(clientUuid, bundleName, permissions);
    }

    public List<KeycloakRoleRepresentation> getRoleComposites(String clientUuid,
                                                              String bundleName) {
        return keycloakAdminClient.getRoleComposites(clientUuid, bundleName);
    }

    public void removeRoleComposite(String clientUuid,
                                    String bundleName,
                                    KeycloakRoleRepresentation permission) {
        keycloakAdminClient.removeRoleComposite(clientUuid, bundleName, permission);
    }

    public void createGroup(String name, String description) {
        keycloakAdminClient.createGroup(name, description);
    }

    public List<KeycloakGroupRepresentation> listGroups() {
        return keycloakAdminClient.listGroups();
    }

    public KeycloakGroupRepresentation getGroup(String groupId) {
        return keycloakAdminClient.getGroup(groupId);
    }

    public void deleteGroup(String groupId) {
        keycloakAdminClient.deleteGroup(groupId);
    }

    public KeycloakUserRoleMappingRepresentation getGroupRoleMappings(String groupId) {
        return keycloakAdminClient.getGroupRoleMappings(groupId);
    }

    public List<KeycloakRoleRepresentation> listGroupClientRoles(String groupId,
                                                                 String clientUuid) {
        return keycloakAdminClient.listGroupClientRoles(groupId, clientUuid);
    }

    public void addGroupClientRoles(String groupId,
                                    String clientUuid,
                                    List<KeycloakRoleRepresentation> roles) {
        keycloakAdminClient.addGroupClientRoles(groupId, clientUuid, roles);
    }

    public void removeGroupClientRole(String groupId,
                                      String clientUuid,
                                      KeycloakRoleRepresentation role) {
        keycloakAdminClient.removeGroupClientRole(groupId, clientUuid, role);
    }

    public List<KeycloakUserRepresentation> listGroupMembers(String groupId,
                                                             int first,
                                                             int max) {
        return keycloakAdminClient.listGroupMembers(groupId, first, max);
    }

    public void addUserToGroup(String keycloakId, String groupId) {
        keycloakAdminClient.addUserToGroup(keycloakId, groupId);
    }

    public void removeUserFromGroup(String keycloakId, String groupId) {
        keycloakAdminClient.removeUserFromGroup(keycloakId, groupId);
    }

    public KeycloakUserRoleMappingRepresentation getUserRoleMappings(String keycloakId) {
        return keycloakAdminClient.getUserRoleMappings(keycloakId);
    }

    public List<KeycloakRoleRepresentation> getUserClientRoles(String keycloakId,
                                                               String clientUuid) {

        return keycloakAdminClient.getUserClientRoles(keycloakId, clientUuid);
    }

    public void assignClientRolesToUser(String keycloakId,
                                        String clientUuid,
                                        List<KeycloakRoleRepresentation> roles) {
        keycloakAdminClient.assignClientRolesToUser(keycloakId, clientUuid, roles);
    }

    public void removeClientRoleFromUser(String keycloakId,
                                         String clientUuid,
                                         KeycloakRoleRepresentation role) {
        keycloakAdminClient.removeClientRoleFromUser(keycloakId, clientUuid, role);
    }

    public List<KeycloakGroupRepresentation> getUserGroups(String keycloakId) {
        return keycloakAdminClient.getUserGroups(keycloakId);
    }

    public List<java.util.Map<String, Object>> listUserCredentials(String keycloakId) {
        return keycloakAdminClient.listUserCredentials(keycloakId);
    }

    public String createClient(KeycloakClientRepresentation representation) {
        return keycloakAdminClient.createClient(representation);
    }

    public List<KeycloakClientRepresentation> listClients(int fetchSize) {
        return keycloakAdminClient.listClients(fetchSize);
    }

    public int countClients(String search) {
        return keycloakAdminClient.countClients(search);
    }

    public KeycloakClientRepresentation getClientById(String clientUuid) {
        return keycloakAdminClient.getClientById(clientUuid);
    }

    public void deleteClient(String clientUuid) {
        keycloakAdminClient.deleteClient(clientUuid);
    }

    public void setClientEnabled(String clientUuid,
                                 boolean enabled) {
        keycloakAdminClient.setClientEnabled(clientUuid, enabled);
    }

    public boolean clientIdExists(String clientId) {
        return keycloakAdminClient.clientIdExists(clientId);
    }
}
