package com.era.ums.modules.roles.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakGroupRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.roles.dto.*;
import com.era.ums.shared.exception.ResourceNotFoundException;
import com.era.ums.shared.response.PagedResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class GroupService {

    private final KeycloakSyncService keycloakSyncService;

    public GroupService(KeycloakSyncService keycloakSyncService) {
        this.keycloakSyncService = keycloakSyncService;
    }

    // ---------------------------------------------------------------
    // Group CRUD
    // ---------------------------------------------------------------

    /**
     * Creates a realm-level group.
     * Keycloak returns 201 no body — we search by name to get the id back.
     * Group names are unique within a realm in Keycloak.
     */
    public GroupResponse createGroup(CreateGroupRequest request) {
        keycloakSyncService.createGroup(request.getName(), request.getDescription());
        log.info("Group created: {}", request.getName());

        // Fetch back by name to get the generated id
        KeycloakGroupRepresentation created = keycloakSyncService.listGroups()
                .stream()
                .filter(g -> request.getName().equals(g.getName()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Group was created but could not be retrieved: " + request.getName()));

        return toGroupResponse(created, List.of(), 0);
    }

    /**
     * Lists all groups with pagination.
     * assignedRoles and memberCount are omitted in list responses
     * to avoid N+1 calls per group.
     */
    public PagedResponse<GroupResponse> listGroups(int page, int size) {
        List<GroupResponse> all = keycloakSyncService.listGroups()
                .stream()
                .map(g -> toGroupResponse(g, List.of(), 0))
                .toList();

        int totalElements = all.size();
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;

        return PagedResponse.<GroupResponse>builder()
                .content(all.subList(fromIndex, toIndex))
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(toIndex >= totalElements)
                .build();
    }

    /**
     * Returns a single group with its assigned role bundles and member count.
     * Roles come from clientRoles map on the group representation.
     * Member count is fetched via a separate lightweight call (max=0 trick
     * is not reliable across Keycloak versions, so we fetch page 0 size 1
     * and use the members endpoint count).
     */
    public GroupResponse getGroup(String groupId) {
        KeycloakGroupRepresentation group = keycloakSyncService.getGroup(groupId);

        List<RoleBundleResponse> assignedRoles = resolveAssignedRoles(group);
        int memberCount = keycloakSyncService.listGroupMembers(groupId, 0, Integer.MAX_VALUE).size();

        return toGroupResponse(group, assignedRoles, memberCount);
    }

    /**
     * Deletes a group by id.
     * Keycloak removes all memberships automatically.
     */
    public void deleteGroup(String groupId) {
        keycloakSyncService.getGroup(groupId); // validate exists
        keycloakSyncService.deleteGroup(groupId);
        log.info("Group deleted: {}", groupId);
    }

    // ---------------------------------------------------------------
    // Role bundle assignment
    // ---------------------------------------------------------------

    /**
     * Assigns a role bundle (composite client role) to a group.
     * Resolves the role name to its full representation before calling
     * Keycloak — the role-mappings endpoint requires the full object.
     */
    public GroupResponse assignRoleBundle(String groupId, AssignRoleBundleRequest request) {
        keycloakSyncService.getGroup(groupId); // validate group exists

        KeycloakRoleRepresentation role = keycloakSyncService.getClientRole(
                request.getClientUuid(), request.getRoleName());

        keycloakSyncService.addGroupClientRoles(groupId, request.getClientUuid(), List.of(role));
        log.info("Assigned role bundle: {} to group: {}", request.getRoleName(), groupId);

        return getGroup(groupId);
    }

    /**
     * Lists role bundles assigned to a group across all clients.
     * Sourced from the clientRoles map already present on the group representation.
     */
    public List<RoleBundleResponse> listGroupRoles(String groupId) {
        KeycloakGroupRepresentation group = keycloakSyncService.getGroup(groupId);
        log.info("Listing role bundles for group: {}", group.getClientRoles());
        return resolveAssignedRoles(group);
    }

    /**
     * Removes a single role bundle from a group.
     * Requires clientUuid to scope the role-mappings DELETE endpoint correctly.
     */
    public void removeRoleBundle(String groupId, String clientUuid, String roleName) {
        keycloakSyncService.getGroup(groupId); // validate group exists

        KeycloakRoleRepresentation role =
                keycloakSyncService.getClientRole(clientUuid, roleName);

        // Verify the role is actually assigned before attempting removal
        List<KeycloakRoleRepresentation> assigned =
                keycloakSyncService.listGroupClientRoles(groupId, clientUuid);

        boolean isAssigned = assigned.stream()
                .anyMatch(r -> roleName.equals(r.getName()));

        if (!isAssigned) {
            throw new ResourceNotFoundException(
                    "Role bundle '" + roleName + "' is not assigned to group '" + groupId + "'");
        }

        keycloakSyncService.removeGroupClientRole(groupId, clientUuid, role);
        log.info("Removed role bundle: {} from group: {}", roleName, groupId);
    }

    // ---------------------------------------------------------------
    // Members
    // ---------------------------------------------------------------

    /**
     * Lists members of a group with pagination.
     * Delegates pagination to Keycloak using first/max params.
     */
    public PagedResponse<GroupMemberResponse> listMembers(String groupId, int page, int size) {
        keycloakSyncService.getGroup(groupId); // validate group exists

        int first = page * size;
        List<GroupMemberResponse> content = keycloakSyncService
                .listGroupMembers(groupId, first, size)
                .stream()
                .map(this::toMemberResponse)
                .toList();

        // Keycloak doesn't return total count on the members endpoint.
        // We fetch one extra to detect hasMore, or fall back to content size.
        // For a precise total, a separate count call would be needed.
        boolean isLast = content.size() < size;
        int totalElements = isLast ? first + content.size() : -1; // -1 = unknown

        return PagedResponse.<GroupMemberResponse>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(-1)
                .last(isLast)
                .build();
    }

    /**
     * Adds a user to a group by their Keycloak user id.
     * The user immediately inherits all permissions from the group's role bundles.
     */
    public void addMember(String groupId, AddGroupMemberRequest request) {
        keycloakSyncService.getGroup(groupId); // validate group exists
        keycloakSyncService.addUserToGroup(request.getUserID(), groupId);
        log.info("Added user: {} to group: {}", request.getUserID(), groupId);
    }

    /**
     * Removes a user from a group.
     * The user loses all permissions inherited from this group's bundles
     * on their next token refresh.
     */
    public void removeMember(String groupId, String keycloakId) {
        keycloakSyncService.getGroup(groupId); // validate group exists
        keycloakSyncService.removeUserFromGroup(keycloakId, groupId);
        log.info("Removed user: {} from group: {}", keycloakId, groupId);
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    /**
     * Resolves the clientRoles map from the group representation into
     * RoleBundleResponse objects. Each entry in clientRoles is
     * clientId → [roleName, roleName, ...].
     *
     * We build lightweight RoleBundleResponse objects here from what
     * is already on the group representation — no extra Keycloak call
     * per role. If full permission details are needed per bundle,
     * callers should use the bundle endpoints directly.
     */
    private List<RoleBundleResponse> resolveAssignedRoles(KeycloakGroupRepresentation group) {
        if (group.getClientRoles() == null || group.getClientRoles().isEmpty()) {
            return List.of();
        }

        return group.getClientRoles().entrySet().stream()
                .flatMap(entry -> {
                    String clientId = entry.getKey();
                    return entry.getValue().stream()
                            .map(roleName -> RoleBundleResponse.builder()

                                    .name(roleName)
                                    .clientId(clientId)
                                    .permissions(List.of()) // not expanded in group context
                                    .build());
                })
                .toList();
    }

    private GroupResponse toGroupResponse(KeycloakGroupRepresentation group,
                                          List<RoleBundleResponse> assignedRoles,
                                          int memberCount) {
        return GroupResponse.builder()
                .id(group.getId())
                .name(group.getName())
                .path(group.getPath())
                .assignedRoles(assignedRoles)
                .memberCount(memberCount)
                .build();
    }

    private GroupMemberResponse toMemberResponse(KeycloakUserRepresentation user) {
        return GroupMemberResponse.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .enabled(Boolean.TRUE.equals(user.getEnabled()))
                .build();
    }
}