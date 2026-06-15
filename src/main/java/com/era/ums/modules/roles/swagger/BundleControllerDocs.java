package com.era.ums.modules.roles.swagger;

import com.era.ums.modules.roles.dto.AssignPermissionsRequest;
import com.era.ums.modules.roles.dto.CreateRoleBundleRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
import com.era.ums.modules.roles.dto.RoleBundleResponse;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Tag(name = "Role Bundle Management", description = "APIs for managing role bundles. A role bundle is a named collection of permissions (e.g. BRANCH_MANAGER bundles USER_VIEW + LOAN_APPROVE). Bundles are assigned to groups or directly to users — not permissions individually.")
@SecurityRequirement(name = "bearerAuth")
public interface BundleControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/roles/clients/{clientUuid}/roles
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Create a role bundle",
            description = """
                    Creates a new role bundle (composite client role) under the specified client.

                    **Notes:**
                    - Bundle names must be uppercase with underscores only — e.g. `BRANCH_MANAGER`, `LOAN_OFFICER`.
                    - A newly created bundle has no permissions. Use the assign-permissions endpoint to add them.
                    - Bundles are scoped to a client — the same bundle name can exist under different clients.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Role bundle created successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Role bundle created successfully",
                              "data": {
                                "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                "name": "BRANCH_MANAGER",
                                "description": "All permissions required for branch management",
                                "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
                                "permissions": []
                              },
                              "timestamp": "2026-06-10T06:10:00.124Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid name format or validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "A role bundle with this name already exists in the client")
    })
    ResponseEntity<ApiResponse<RoleBundleResponse>> createBundle(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Valid @RequestBody CreateRoleBundleRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/roles/clients/{clientUuid}/roles
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List role bundles for a client",
            description = """
                    Returns a paginated list of all role bundles defined for the specified client, with their assigned permissions inline.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Role bundle list returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "content": [
                                  {
                                    "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                    "name": "BRANCH_MANAGER",
                                    "description": "All permissions required for branch management",
                                    "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
                                    "permissions": [
                                      {
                                        "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                        "name": "USER_VIEW",
                                        "description": "Allows viewing user profiles",
                                        "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                      }
                                    ]
                                  }
                                ],
                                "page": 0,
                                "size": 20,
                                "totalElements": 1,
                                "totalPages": 1,
                                "last": true
                              },
                              "timestamp": "2026-06-10T06:12:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token")
    })
    ResponseEntity<ApiResponse<PagedResponse<RoleBundleResponse>>> listBundles(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Page number, zero-based", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/roles/clients/{clientUuid}/roles/{name}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Get a role bundle by name",
            description = """
                    Returns the details of a single role bundle including all its assigned permissions.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Role bundle returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                "name": "BRANCH_MANAGER",
                                "description": "All permissions required for branch management",
                                "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
                                "permissions": [
                                  {
                                    "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                    "name": "USER_VIEW",
                                    "description": "Allows viewing user profiles",
                                    "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                  }
                                ]
                              },
                              "timestamp": "2026-06-10T06:15:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Role bundle or client not found")
    })
    ResponseEntity<ApiResponse<RoleBundleResponse>> getBundle(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Role bundle name", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /api/v1/roles/clients/{clientUuid}/roles/{name}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Delete a role bundle",
            description = """
                    Permanently deletes a role bundle from the specified client.

                    **Warning:**
                    - Deleting a bundle removes it from all groups and users it was assigned to.
                    - The individual permissions inside the bundle are NOT deleted — only the bundle itself is removed.
                    - Users who had access through this bundle will lose it immediately.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Role bundle deleted successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Role bundle deleted successfully",
                              "data": null,
                              "timestamp": "2026-06-10T06:18:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Role bundle or client not found")
    })
    ResponseEntity<ApiResponse<String>> deleteBundle(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Role bundle name to delete", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name);

    // -------------------------------------------------------------------------
    // API 5 — POST /api/v1/roles/clients/{clientUuid}/roles/{name}/permissions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Assign permissions to a role bundle",
            description = """
                    Adds one or more permissions to a role bundle. The bundle becomes a composite role containing all assigned permissions.

                    **Notes:**
                    - All permission names in the request must already exist in the same client. Unknown names will be rejected by Keycloak.
                    - Assigning a permission that is already in the bundle is safe — it will not cause duplicates.
                    - Returns the updated bundle with all current permissions.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Permissions assigned — updated bundle returned",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Permissions assigned successfully",
                              "data": {
                                "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                "name": "BRANCH_MANAGER",
                                "description": "All permissions required for branch management",
                                "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
                                "permissions": [
                                  {
                                    "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                    "name": "USER_VIEW",
                                    "description": "Allows viewing user profiles",
                                    "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                  },
                                  {
                                    "id": "f8e7d6c5-b4a3-2109-8765-4321fedcba98",
                                    "name": "USER_CREATE",
                                    "description": "Allows creating new user accounts",
                                    "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                  }
                                ]
                              },
                              "timestamp": "2026-06-10T06:22:00.152Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Permission names list is empty"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Role bundle, client, or one of the permission names not found")
    })
    ResponseEntity<ApiResponse<RoleBundleResponse>> assignPermissions(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Role bundle name", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name,
            @Valid @RequestBody AssignPermissionsRequest request);

    // -------------------------------------------------------------------------
    // API 6 — GET /api/v1/roles/clients/{clientUuid}/roles/{name}/permissions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List permissions in a role bundle",
            description = """
                    Returns all permissions currently assigned to the specified role bundle.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Permission list returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": [
                                {
                                  "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                  "name": "USER_VIEW",
                                  "description": "Allows viewing user profiles",
                                  "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                },
                                {
                                  "id": "f8e7d6c5-b4a3-2109-8765-4321fedcba98",
                                  "name": "USER_CREATE",
                                  "description": "Allows creating new user accounts",
                                  "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                }
                              ],
                              "timestamp": "2026-06-10T06:25:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Role bundle or client not found")
    })
    ResponseEntity<ApiResponse<List<PermissionResponse>>> listBundlePermissions(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Role bundle name", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name);

    // -------------------------------------------------------------------------
    // API 7 — DELETE /api/v1/roles/clients/{clientUuid}/roles/{name}/permissions/{permissionName}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Remove a permission from a role bundle",
            description = """
                    Removes a single permission from a role bundle.

                    **Notes:**
                    - The permission itself is NOT deleted — it remains available in the client to be used in other bundles.
                    - Only the link between this bundle and this permission is removed.
                    - Users and groups assigned this bundle will immediately lose access to the removed permission.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Permission removed from bundle successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Permission removed from bundle successfully",
                              "data": null,
                              "timestamp": "2026-06-10T06:30:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Role bundle, client, or permission not found")
    })
    ResponseEntity<ApiResponse<RoleBundleResponse>> removePermission(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Role bundle name", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name,
            @Parameter(description = "Permission name to remove from the bundle", example = "USER_VIEW", required = true)
            @PathVariable String permissionName);
}
