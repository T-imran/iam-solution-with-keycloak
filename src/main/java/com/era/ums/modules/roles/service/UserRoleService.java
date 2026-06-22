package com.era.ums.modules.roles.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakGroupRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRoleMappingRepresentation;
import com.era.ums.modules.roles.dto.AssignUserRoleRequest;
import com.era.ums.modules.roles.dto.UserRoleResponse;
import com.era.ums.shared.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class UserRoleService {

    private final KeycloakSyncService keycloakSyncService;

    public UserRoleService(KeycloakSyncService keycloakSyncService) {
        this.keycloakSyncService = keycloakSyncService;
    }

    /**
     * Directly assigns a role bundle to a user.
     * Resolves the role name to its full Keycloak representation first —
     * the role-mappings POST endpoint requires the full object, not just the name.
     */
    public void assignRole(String keycloakId, AssignUserRoleRequest request) {
        KeycloakRoleRepresentation role =
                keycloakSyncService.getClientRole(request.getClientUuid(), request.getRoleName());

        keycloakSyncService.assignClientRolesToUser(
                keycloakId, request.getClientUuid(), List.of(role));

        log.info("Directly assigned role: {} to user: {}", request.getRoleName(), keycloakId);
    }

    /**
     * Returns all roles for a user — both direct assignments and group-inherited ones.
     *
     * Direct roles come from GET /users/{id}/role-mappings (clientMappings section).
     * Group-inherited roles are resolved by fetching the user's groups and expanding
     * the clientRoles map on each group representation.
     *
     * The response distinguishes source (DIRECT vs GROUP) so the admin UI can
     * show clearly why a user holds a given role.
     *
     * Note: Keycloak's /role-mappings endpoint only returns direct client role
     * assignments in clientMappings. Group-inherited roles are NOT included there —
     * that is why we resolve groups separately.
     */
    public List<UserRoleResponse> listRoles(String keycloakId) {
        List<UserRoleResponse> result = new ArrayList<>();

        // Direct assignments — from clientMappings on the role-mappings response
        KeycloakUserRoleMappingRepresentation mappings =
                keycloakSyncService.getUserRoleMappings(keycloakId);

        if (mappings.getClientMappings() != null) {
            for (Map.Entry<String, KeycloakUserRoleMappingRepresentation.ClientMapping>
                    entry : mappings.getClientMappings().entrySet()) {

                KeycloakUserRoleMappingRepresentation.ClientMapping clientMapping =
                        entry.getValue();

                if (clientMapping.getMappings() != null) {
                    clientMapping.getMappings().forEach(role ->
                            result.add(UserRoleResponse.builder()
                                    .roleId(role.getId())
                                    .roleName(role.getName())
                                    .clientId(clientMapping.getId())
                                    .source(UserRoleResponse.RoleSource.DIRECT)
                                    .groupName(null)
                                    .groupId(null)
                                    .build())
                    );
                }
            }
        }

        // Group-inherited assignments — /users/{id}/groups returns metadata only (no clientRoles).
        // Must call /groups/{id}/role-mappings per group to get full role representations with IDs.
        List<KeycloakGroupRepresentation> groups =
                keycloakSyncService.getUserGroups(keycloakId);

        for (KeycloakGroupRepresentation group : groups) {
            KeycloakUserRoleMappingRepresentation groupMappings =
                    keycloakSyncService.getGroupRoleMappings(group.getId());

            if (groupMappings.getClientMappings() == null) {
                continue;
            }

            for (Map.Entry<String, KeycloakUserRoleMappingRepresentation.ClientMapping> entry :
                    groupMappings.getClientMappings().entrySet()) {

                KeycloakUserRoleMappingRepresentation.ClientMapping clientMapping =
                        entry.getValue();

                if (clientMapping.getMappings() != null) {
                    clientMapping.getMappings().forEach(role ->
                            result.add(UserRoleResponse.builder()
                                    .roleId(role.getId())
                                    .roleName(role.getName())
                                    .clientId(clientMapping.getId())
                                    .source(UserRoleResponse.RoleSource.GROUP)
                                    .groupName(group.getName())
                                    .groupId(group.getId())
                                    .build())
                    );
                }
            }
        }

        return result;
    }

    /**
     * Removes a direct role assignment from a user.
     *
     * Validates the role is actually directly assigned — not just inherited
     * via a group — before attempting removal. If the role is only group-inherited,
     * we reject the call with a clear message pointing the admin to the group.
     *
     * Keycloak would silently succeed on a DELETE for a non-assigned role,
     * so this guard is entirely our responsibility.
     */
    public void removeRole(String keycloakId, String clientUuid, String roleName) {
        // Verify direct assignment exists
        List<KeycloakRoleRepresentation> directRoles =
                keycloakSyncService.getUserClientRoles(keycloakId, clientUuid);

        boolean isDirectlyAssigned = directRoles.stream()
                .anyMatch(r -> roleName.equals(r.getName()));

        if (!isDirectlyAssigned) {
            // Check if it is group-inherited to give a better error message
            boolean isGroupInherited = keycloakSyncService.getUserGroups(keycloakId)
                    .stream()
                    .flatMap(g -> g.getClientRoles() != null
                            ? g.getClientRoles().values().stream().flatMap(List::stream)
                            : java.util.stream.Stream.empty())
                    .anyMatch(roleName::equals);

            if (isGroupInherited) {
                throw new IllegalArgumentException(
                        "Role '" + roleName + "' is inherited via a group, not directly assigned. "
                                + "Remove the user from the group instead.");
            }

            throw new ResourceNotFoundException(
                    "Role '" + roleName + "' is not assigned to the user.");
            // "Role '" + roleName + "' is not assigned to user '" + keycloakId + "'");
        }

        KeycloakRoleRepresentation role =
                keycloakSyncService.getClientRole(clientUuid, roleName);

        keycloakSyncService.removeClientRoleFromUser(keycloakId, clientUuid, role);
        log.info("Removed direct role: {} from user: {}", roleName, keycloakId);
    }
}
