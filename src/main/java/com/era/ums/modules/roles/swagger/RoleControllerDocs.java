package com.era.ums.modules.roles.swagger;

import com.era.ums.modules.roles.dto.CreatePermissionRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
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

@Tag(name = "Permission Management", description = "APIs for managing fine-grained permissions scoped to a Keycloak client. Permissions are non-composite client roles — each one represents a single action (e.g. USER_CREATE, LOAN_APPROVE). They are assigned to role bundles, not directly to users.")
@SecurityRequirement(name = "bearerAuth")
public interface RoleControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/roles/clients/{clientUuid}/permissions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Create a permission",
            description = """
                    Creates a new permission for the specified Keycloak client.

                    **Notes:**
                    - Permission names must be uppercase with underscores only — e.g. `USER_CREATE`, `LOAN_APPROVE`.
                    - Permission names must be unique within the same client.
                    - Permissions are created as non-composite client roles in Keycloak.
                    - After creation, assign the permission to a role bundle via the Bundle API.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Permission created successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Permission created successfully",
                              "data": {
                                "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                "name": "USER_VIEW",
                                "description": "Allows viewing user profiles and the user list",
                                "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                              },
                              "timestamp": "2026-06-10T05:22:11.104Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid name format or validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "A permission with this name already exists in the client")
    })
    ResponseEntity<ApiResponse<PermissionResponse>> createPermission(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Valid @RequestBody CreatePermissionRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/roles/clients/{clientUuid}/permissions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List permissions for a client",
            description = """
                    Returns a paginated list of all permissions defined for the specified client.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Permission list returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "content": [
                                  {
                                    "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                    "name": "USER_VIEW",
                                    "description": "Allows viewing user profiles and the user list",
                                    "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                  },
                                  {
                                    "id": "f8e7d6c5-b4a3-2109-8765-4321fedcba98",
                                    "name": "USER_CREATE",
                                    "description": "Allows creating new user accounts",
                                    "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                  }
                                ],
                                "page": 0,
                                "size": 20,
                                "totalElements": 2,
                                "totalPages": 1,
                                "last": true
                              },
                              "timestamp": "2026-06-10T05:25:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token")
    })
    ResponseEntity<ApiResponse<PagedResponse<PermissionResponse>>> listPermissions(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Page number, zero-based", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/roles/clients/{clientUuid}/permissions/{name}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Get a permission by name",
            description = """
                    Returns the details of a single permission by its name within a client.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Permission returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                "name": "USER_VIEW",
                                "description": "Allows viewing user profiles and the user list",
                                "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                              },
                              "timestamp": "2026-06-10T05:30:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Permission or client not found")
    })
    ResponseEntity<ApiResponse<PermissionResponse>> getPermission(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Permission name", example = "USER_VIEW", required = true)
            @PathVariable String name);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /api/v1/roles/clients/{clientUuid}/permissions/{name}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Delete a permission",
            description = """
                    Permanently deletes a permission from the specified client.

                    **Warning:**
                    - Deleting a permission removes it from all role bundles that currently include it.
                    - Any users or groups that had access through this permission will lose it immediately.
                    - This action cannot be undone.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Permission deleted successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Permission deleted successfully",
                              "data": null,
                              "timestamp": "2026-06-10T05:35:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Permission or client not found")
    })
    ResponseEntity<ApiResponse<String>> deletePermission(
            @Parameter(description = "Keycloak client UUID", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Permission name to delete", example = "USER_VIEW", required = true)
            @PathVariable String name);
}
