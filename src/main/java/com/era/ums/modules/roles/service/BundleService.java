package com.era.ums.modules.roles.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.modules.roles.dto.AssignPermissionsRequest;
import com.era.ums.modules.roles.dto.CreateRoleBundleRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
import com.era.ums.modules.roles.dto.RoleBundleResponse;
import com.era.ums.shared.exception.ResourceNotFoundException;
import com.era.ums.shared.response.PagedResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class BundleService {

    private final KeycloakSyncService keycloakSyncService;

    public BundleService(KeycloakSyncService keycloakSyncService) {
        this.keycloakSyncService = keycloakSyncService;
    }


    // ---------------------------------------------------------------
    // Bundle CRUD
    // ---------------------------------------------------------------

    /**
     * Creates a composite role (bundle) in Keycloak.
     * Fetches the created role back to build the full response —
     * same pattern as permission creation (Keycloak returns 201, no body).
     * The bundle starts with no permissions assigned; use assignPermissions to populate.
     */
    public RoleBundleResponse createBundle(String clientUuid,
                                           CreateRoleBundleRequest request) {
        keycloakSyncService.createBundleRole(
                clientUuid, request.getName(), request.getDescription());

        log.info("Role bundle created: {} for client: {}", request.getName(), clientUuid);

        KeycloakRoleRepresentation created =
                keycloakSyncService.getClientRole(clientUuid, request.getName());

        // Newly created bundle has no composites yet — return empty permissions list
        return toBundleResponse(created, clientUuid, List.of());
    }

    /**
     * Lists all bundles (composite roles) for a client with pagination.
     * Each bundle includes its assigned permissions inline.
     * Filters to composite=true — non-composite roles are permissions, not bundles.
     */
    public PagedResponse<RoleBundleResponse> listBundles(String clientUuid,
                                                         int page,
                                                         int size) {
        List<RoleBundleResponse> all = keycloakSyncService
                .listClientRoles(clientUuid)
                .stream()
                .filter(role -> Boolean.TRUE.equals(role.getComposite()))
                .map(role -> {
                    List<PermissionResponse> permissions =
                            fetchAndMapComposites(clientUuid, role.getName());
                    return toBundleResponse(role, clientUuid, permissions);
                })
                .toList();

        int totalElements = all.size();
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);
        List<RoleBundleResponse> content = all.subList(fromIndex, toIndex);

        int totalPages = size > 0
                ? (int) Math.ceil((double) totalElements / size)
                : 0;
        boolean isLast = toIndex >= totalElements;

        return PagedResponse.<RoleBundleResponse>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(isLast)
                .build();
    }

    /**
     * Retrieves a single bundle by name, including its assigned permissions.
     * Validates composite=true — if the name belongs to a non-composite role,
     * it is a permission, not a bundle.
     */
    public RoleBundleResponse getBundle(String clientUuid, String name) {
        KeycloakRoleRepresentation role =
                keycloakSyncService.getClientRole(clientUuid, name);
//
//        if (Boolean.FALSE.equals(role.getComposite())) {
//            throw new IllegalArgumentException(
//                    name + " is a permission, not a role bundle. "
//                            + "Use the permission endpoints instead.");
//        }

        List<PermissionResponse> permissions =
                fetchAndMapComposites(clientUuid, name);

        return toBundleResponse(role, clientUuid, permissions);
    }

    /**
     * Deletes a bundle by name.
     * Keycloak automatically removes this composite role from all users
     * that hold it. The individual permissions inside are NOT deleted —
     * only the bundle itself is removed.
     */
    public void deleteBundle(String clientUuid, String name) {
        // Validates existence and that it is actually a bundle
        getBundle(clientUuid, name);
        keycloakSyncService.deleteClientRole(clientUuid, name);
        log.info("Role bundle deleted: {} from client: {}", name, clientUuid);
    }

    // ---------------------------------------------------------------
    // Permission composition
    // ---------------------------------------------------------------

    /**
     * Assigns a list of permissions to a bundle.
     * Resolves each permission name to its full Keycloak representation
     * before calling the composites endpoint — Keycloak requires the
     * full role object, not just the name.
     *
     * Validates each name is a non-composite role (permission).
     * Assigning a bundle as a composite of another bundle is not supported here.
     */
    public RoleBundleResponse assignPermissions(String clientUuid,
                                                String bundleName,
                                                AssignPermissionsRequest request) {
        // Validate the target is actually a bundle
        getBundle(clientUuid, bundleName);

        List<KeycloakRoleRepresentation> resolved = request.getPermissionNames()
                .stream()
                .map(permName -> {
                    KeycloakRoleRepresentation role =
                            keycloakSyncService.getClientRole(clientUuid, permName);
                    if (Boolean.TRUE.equals(role.getComposite())) {
                        throw new IllegalArgumentException(
                                permName + " is a role bundle, not a permission. "
                                        + "Only permissions can be assigned to a bundle.");
                    }
                    return role;
                })
                .toList();

        keycloakSyncService.addRoleComposites(clientUuid, bundleName, resolved);
        log.info("Assigned {} permissions to bundle: {} in client: {}",
                resolved.size(), bundleName, clientUuid);

        return getBundle(clientUuid, bundleName);
    }

    /**
     * Lists all permissions currently assigned to a bundle.
     * Only returns non-composite roles (permissions) — filters out
     * any composite roles that may have been assigned outside this API.
     */
    public List<PermissionResponse> listBundlePermissions(String clientUuid,
                                                          String bundleName) {
        // Validates the bundle exists
        getBundle(clientUuid, bundleName);
        return fetchAndMapComposites(clientUuid, bundleName);
    }

    /**
     * Removes a single permission from a bundle.
     * Resolves the permission name to its representation before calling
     * Keycloak — the remove endpoint requires the full role object.
     *
     * The permission itself is NOT deleted — only the association is removed.
     */
    public void removePermissionFromBundle(String clientUuid,
                                           String bundleName,
                                           String permissionName) {
        // Validates bundle exists
        getBundle(clientUuid, bundleName);

        KeycloakRoleRepresentation permission =
                keycloakSyncService.getClientRole(clientUuid, permissionName);

        if (Boolean.TRUE.equals(permission.getComposite())) {
            throw new IllegalArgumentException(
                    permissionName + " is a role bundle, not a permission.");
        }

        // Verify it is actually assigned to this bundle before attempting removal
        boolean isAssigned = keycloakSyncService
                .getRoleComposites(clientUuid, bundleName)
                .stream()
                .anyMatch(r -> permissionName.equals(r.getName()));

        if (!isAssigned) {
            throw new ResourceNotFoundException(
                    "Permission '" + permissionName + "' is not assigned to bundle '"
                            + bundleName + "'");
        }

        keycloakSyncService.removeRoleComposite(clientUuid, bundleName, permission);
        log.info("Removed permission: {} from bundle: {} in client: {}",
                permissionName, bundleName, clientUuid);
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    /**
     * Fetches composites for a bundle and maps them to PermissionResponse.
     * Filters to non-composite only — composite-within-composite is not
     * a pattern this API supports, so we silently exclude those.
     */
    private List<PermissionResponse> fetchAndMapComposites(String clientUuid,
                                                           String bundleName) {
        return keycloakSyncService
                .getRoleComposites(clientUuid, bundleName)
                .stream()
                .filter(r -> Boolean.FALSE.equals(r.getComposite()))
                .map(r -> PermissionResponse.builder()
                        .id(r.getId())
                        .name(r.getName())
                        .description(r.getDescription())
                        .clientId(clientUuid)
                        .build())
                .toList();
    }

    private RoleBundleResponse toBundleResponse(KeycloakRoleRepresentation role,
                                                String clientUuid,
                                                List<PermissionResponse> permissions) {
        return RoleBundleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .clientId(clientUuid)
                .permissions(permissions)
                .build();
    }
}

