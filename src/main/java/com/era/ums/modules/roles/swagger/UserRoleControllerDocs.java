package com.era.ums.modules.roles.swagger;

import com.era.ums.modules.roles.dto.AssignUserRoleRequest;
import com.era.ums.modules.roles.dto.UserRoleResponse;
import com.era.ums.shared.response.ApiResponse;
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

@Tag(name = "User Role Assignment", description = "APIs for managing role bundle assignments directly on a user. A user's effective permissions come from both direct assignments (managed here) and group-inherited assignments (managed via the Group API).")
@SecurityRequirement(name = "bearerAuth")
public interface UserRoleControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/users/{UserID}/roles
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Assign a role bundle directly to a user",
            description = """
                    Assigns a role bundle to a user as a direct assignment, independent of any group membership.

                    **Notes:**
                    - This does not affect the user's group memberships.
                    - Direct assignments are shown with `source: DIRECT` in the list-roles response.
                    - To assign a role to many users at once, consider adding them to a group that has the bundle assigned.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Role assigned to user successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Role assigned to user successfully",
                              "data": null,
                              "timestamp": "2026-06-10T09:00:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User, client, or role bundle not found")
    })
    ResponseEntity<ApiResponse<String>> assignRole(
            @Parameter(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d", required = true)
            @PathVariable String UserID,
            @Valid @RequestBody AssignUserRoleRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/users/{UserID}/roles
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List all roles for a user",
            description = """
                    Returns all role bundles assigned to the user — both direct assignments and roles inherited through group membership.

                    **Response fields:**
                    - `source: DIRECT` — the bundle was assigned directly to the user.
                    - `source: GROUP` — the bundle was inherited through a group. `groupName` and `groupId` are populated.
                    - `groupName` and `groupId` are `null` for direct assignments.

                    **Notes:**
                    - This gives a complete picture of the user's effective permissions across all sources.
                    - To remove a group-inherited role, remove the user from the group — not through this endpoint.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User role list returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": [
                                {
                                  "roleId": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                  "roleName": "BRANCH_MANAGER",
                                  "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
                                  "source": "DIRECT",
                                  "groupName": null,
                                  "groupId": null
                                },
                                {
                                  "roleId": "d4e5f6a7-b8c9-0d1e-2f3a-4b5c6d7e8f9a",
                                  "roleName": "LOAN_OFFICER",
                                  "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
                                  "source": "GROUP",
                                  "groupName": "Dhaka Branch Managers",
                                  "groupId": "c1d2e3f4-a5b6-7890-cdef-1234567890ab"
                                }
                              ],
                              "timestamp": "2026-06-10T09:05:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    ResponseEntity<ApiResponse<List<UserRoleResponse>>> listRoles(
            @Parameter(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d", required = true)
            @PathVariable String UserID);

    // -------------------------------------------------------------------------
    // API 3 — DELETE /api/v1/users/{UserID}/roles/{roleName}?clientUuid=
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Remove a direct role assignment from a user",
            description = """
                    Removes a role bundle that was directly assigned to the user.

                    **Notes:**
                    - `clientUuid` is required as a query parameter to scope the Keycloak call correctly.
                    - Returns `400` if the role is only group-inherited — you cannot remove inherited roles here.
                      To remove a group-inherited role, remove the user from the group via the Group API.
                    - The role bundle itself is NOT deleted — only the direct assignment on this user is removed.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Role removed from user successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Role removed from user successfully",
                              "data": null,
                              "timestamp": "2026-06-10T09:10:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Role is group-inherited and cannot be removed here — remove the user from the group instead"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User, client, or role bundle not found")
    })
    ResponseEntity<ApiResponse<String>> removeRole(
            @Parameter(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d", required = true)
            @PathVariable String UserID,
            @Parameter(description = "Role bundle name to remove", example = "BRANCH_MANAGER", required = true)
            @PathVariable String roleName,
            @Parameter(description = "Keycloak client UUID that owns the role bundle", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @RequestParam String clientUuid);
}
