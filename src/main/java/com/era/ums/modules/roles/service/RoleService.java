package com.era.ums.modules.roles.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.modules.roles.dto.CreatePermissionRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
import com.era.ums.shared.response.PagedResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class RoleService {

    private final KeycloakSyncService keycloakSyncService;

    public RoleService(KeycloakSyncService keycloakSyncService) {
        this.keycloakSyncService = keycloakSyncService;
    }

    // ---------------------------------------------------------------
    // Permissions (non-composite client roles)
    // ---------------------------------------------------------------

    /**
     * Creates a permission (non-composite client role) in Keycloak.
     * After creation fetches the created role to return full details.
     * Why: Keycloak's create endpoint returns 201 with no body —
     * same pattern as user creation, we fetch to build the response.
     */
    public PermissionResponse createPermission(String clientUuid,
                                               CreatePermissionRequest request) {
        keycloakSyncService.createClientRole(
                clientUuid, request.getName(), request.getDescription());

        log.info("Permission created: {} for client: {}", request.getName(), clientUuid);

        return toPermissionResponse(
                keycloakSyncService.getClientRole(clientUuid, request.getName()),
                clientUuid);
    }

    /**
     * Lists all permissions for a client with pagination.
     * Filters to non-composite roles only — composite roles are bundles,
     * not individual permissions.
     */
    public PagedResponse<PermissionResponse> listPermissions(String clientUuid,
                                                             int page,
                                                             int size) {
        List<PermissionResponse> all = keycloakSyncService
                .listClientRoles(clientUuid)
                .stream()
                .filter(role -> Boolean.FALSE.equals(role.getComposite()))
                .map(role -> toPermissionResponse(role, clientUuid))
                .toList();

        int totalElements = all.size();
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);
        List<PermissionResponse> content = all.subList(fromIndex, toIndex);

        int totalPages = size > 0
                ? (int) Math.ceil((double) totalElements / size)
                : 0;
        boolean isLast = toIndex >= totalElements;

        return PagedResponse.<PermissionResponse>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(isLast)
                .build();
    }

    /**
     * Retrieves a single permission by name.
     * Validates it is non-composite — if composite, it's a bundle not a permission.
     */
    public PermissionResponse getPermission(String clientUuid, String name) {
        KeycloakRoleRepresentation role =
                keycloakSyncService.getClientRole(clientUuid, name);

        if (Boolean.TRUE.equals(role.getComposite())) {
            throw new IllegalArgumentException(
                    name + " is a role bundle, not a permission. "
                            + "Use the role bundle endpoints instead.");
        }

        return toPermissionResponse(role, clientUuid);
    }

    /**
     * Deletes a permission by name.
     * Keycloak automatically removes it from all users and bundles
     * that reference it — no manual cleanup needed.
     */
    public void deletePermission(String clientUuid, String name) {
        // Verify it exists and is a permission before deleting
        getPermission(clientUuid, name);
        keycloakSyncService.deleteClientRole(clientUuid, name);
        log.info("Permission deleted: {} from client: {}", name, clientUuid);
    }

    // ---------------------------------------------------------------
    // Mapper
    // ---------------------------------------------------------------

    private PermissionResponse toPermissionResponse(KeycloakRoleRepresentation role,
                                                    String clientUuid) {
        return PermissionResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .clientId(clientUuid)
                .build();
    }
}
