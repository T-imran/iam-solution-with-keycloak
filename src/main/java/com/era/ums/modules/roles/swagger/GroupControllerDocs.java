package com.era.ums.modules.roles.swagger;

import com.era.ums.modules.roles.dto.AddGroupMemberRequest;
import com.era.ums.modules.roles.dto.AssignRoleBundleRequest;
import com.era.ums.modules.roles.dto.CreateGroupRequest;
import com.era.ums.modules.roles.dto.GroupMemberResponse;
import com.era.ums.modules.roles.dto.GroupResponse;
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

@Tag(name = "Group Management", description = "APIs for managing groups. Groups are realm-level containers in Keycloak. Assign role bundles to a group and all members of that group inherit those permissions automatically.")
@SecurityRequirement(name = "bearerAuth")
public interface GroupControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/groups
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Create a group",
            description = """
                    Creates a new group in Keycloak.

                    **Notes:**
                    - Group names must be unique across the realm.
                    - A newly created group has no members and no role bundles assigned.
                    - Use the assign-role-bundle and add-member endpoints to populate the group.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Group created successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Group created successfully",
                              "data": {
                                "id": "c1d2e3f4-a5b6-7890-cdef-1234567890ab",
                                "name": "Dhaka Branch Managers",
                                "path": "/Dhaka Branch Managers",
                                "assignedRoles": [],
                                "memberCount": 0
                              },
                              "timestamp": "2026-06-10T08:00:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "A group with this name already exists")
    })
    ResponseEntity<ApiResponse<GroupResponse>> createGroup(@Valid @RequestBody CreateGroupRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/groups
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List groups",
            description = """
                    Returns a paginated list of all groups.

                    **Notes:**
                    - `memberCount` is always `0` in list responses to avoid N+1 calls to Keycloak.
                      Use the single GET endpoint to get the actual member count for a specific group.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Group list returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "content": [
                                  {
                                    "id": "c1d2e3f4-a5b6-7890-cdef-1234567890ab",
                                    "name": "Dhaka Branch Managers",
                                    "path": "/Dhaka Branch Managers",
                                    "assignedRoles": [],
                                    "memberCount": 0
                                  }
                                ],
                                "page": 0,
                                "size": 20,
                                "totalElements": 1,
                                "totalPages": 1,
                                "last": true
                              },
                              "timestamp": "2026-06-10T08:05:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token")
    })
    ResponseEntity<ApiResponse<PagedResponse<GroupResponse>>> listGroups(
            @Parameter(description = "Page number, zero-based", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/groups/{groupId}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Get a group",
            description = """
                    Returns the full details of a group including its assigned role bundles and member count.

                    **Notes:**
                    - `memberCount` is populated here (unlike in list responses).
                    - `assignedRoles` includes each bundle with its permissions inline.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Group returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "id": "c1d2e3f4-a5b6-7890-cdef-1234567890ab",
                                "name": "Dhaka Branch Managers",
                                "path": "/Dhaka Branch Managers",
                                "assignedRoles": [
                                  {
                                    "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                    "name": "BRANCH_MANAGER",
                                    "description": "All permissions for branch management",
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
                                "memberCount": 12
                              },
                              "timestamp": "2026-06-10T08:10:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found")
    })
    ResponseEntity<ApiResponse<GroupResponse>> getGroup(
            @Parameter(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab", required = true)
            @PathVariable String groupId);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /api/v1/groups/{groupId}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Delete a group",
            description = """
                    Permanently deletes a group from Keycloak.

                    **Warning:**
                    - All users who were members of this group will immediately lose any roles that were inherited through it.
                    - The role bundles assigned to the group are NOT deleted — only the group and its memberships are removed.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Group deleted successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Group deleted successfully",
                              "data": null,
                              "timestamp": "2026-06-10T08:15:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found")
    })
    ResponseEntity<ApiResponse<String>> deleteGroup(
            @Parameter(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab", required = true)
            @PathVariable String groupId);

    // -------------------------------------------------------------------------
    // API 5 — POST /api/v1/groups/{groupId}/roles
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Assign a role bundle to a group",
            description = """
                    Assigns a role bundle to the group. All current and future members of the group will inherit the permissions in this bundle.

                    **Notes:**
                    - `clientUuid` is required because role bundles are client-scoped in Keycloak, while groups are realm-level.
                    - The `roleName` must match an existing bundle in the specified client.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Role bundle assigned to group successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Role bundle assigned to group successfully",
                              "data": {
                                "id": "c1d2e3f4-a5b6-7890-cdef-1234567890ab",
                                "name": "Dhaka Branch Managers",
                                "path": "/Dhaka Branch Managers",
                                "assignedRoles": [
                                  {
                                    "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                    "name": "BRANCH_MANAGER",
                                    "description": "All permissions for branch management",
                                    "clientId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
                                    "permissions": []
                                  }
                                ],
                                "memberCount": 0
                              },
                              "timestamp": "2026-06-10T08:20:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group, client, or role bundle not found")
    })
    ResponseEntity<ApiResponse<GroupResponse>> assignRoleBundle(
            @Parameter(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab", required = true)
            @PathVariable String groupId,
            @Valid @RequestBody AssignRoleBundleRequest request);

    // -------------------------------------------------------------------------
    // API 6 — GET /api/v1/groups/{groupId}/roles
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List role bundles assigned to a group",
            description = """
                    Returns all role bundles currently assigned to the group, with their permissions inline.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Group role list returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": [
                                {
                                  "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                  "name": "BRANCH_MANAGER",
                                  "description": "All permissions for branch management",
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
                              "timestamp": "2026-06-10T08:25:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found")
    })
    ResponseEntity<ApiResponse<List<RoleBundleResponse>>> listGroupRoles(
            @Parameter(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab", required = true)
            @PathVariable String groupId);

    // -------------------------------------------------------------------------
    // API 7 — DELETE /api/v1/groups/{groupId}/roles/{roleName}?clientUuid=
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Remove a role bundle from a group",
            description = """
                    Removes a role bundle assignment from the group. Members will immediately lose permissions from this bundle unless they have it assigned directly or through another group.

                    **Notes:**
                    - `clientUuid` is required as a query parameter because Keycloak needs the client scope to resolve the role-mapping deletion.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Role bundle removed from group successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Role bundle removed from group successfully",
                              "data": null,
                              "timestamp": "2026-06-10T08:30:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group, client, or role bundle not found")
    })
    ResponseEntity<ApiResponse<String>> removeRoleBundle(
            @Parameter(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab", required = true)
            @PathVariable String groupId,
            @Parameter(description = "Role bundle name to remove", example = "BRANCH_MANAGER", required = true)
            @PathVariable String roleName,
            @Parameter(description = "Keycloak client UUID that owns the role bundle", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @RequestParam String clientUuid);

    // -------------------------------------------------------------------------
    // API 8 — GET /api/v1/groups/{groupId}/users
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List group members",
            description = """
                    Returns a paginated list of users who are members of the group.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Member list returned successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "content": [
                                  {
                                    "userId": "071af8b2-02b9-47b1-aad0-2a3dc646224d",
                                    "username": "ahmed.khan",
                                    "email": "ahmed.khan@era.com",
                                    "firstName": "Ahmed",
                                    "lastName": "Khan",
                                    "enabled": true
                                  }
                                ],
                                "page": 0,
                                "size": 20,
                                "totalElements": 1,
                                "totalPages": 1,
                                "last": true
                              },
                              "timestamp": "2026-06-10T08:35:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found")
    })
    ResponseEntity<ApiResponse<PagedResponse<GroupMemberResponse>>> listMembers(
            @Parameter(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab", required = true)
            @PathVariable String groupId,
            @Parameter(description = "Page number, zero-based", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 9 — POST /api/v1/groups/{groupId}/users
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Add a user to a group",
            description = """
                    Adds a user to the group. The user immediately inherits all role bundles assigned to the group.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User added to group successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "User added to group successfully",
                              "data": null,
                              "timestamp": "2026-06-10T08:40:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group or user not found")
    })
    ResponseEntity<ApiResponse<String>> addMember(
            @Parameter(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab", required = true)
            @PathVariable String groupId,
            @Valid @RequestBody AddGroupMemberRequest request);

    // -------------------------------------------------------------------------
    // API 10 — DELETE /api/v1/groups/{groupId}/users/{userId}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Remove a user from a group",
            description = """
                    Removes a user from the group. The user immediately loses all role bundles inherited from this group,
                    unless those bundles are also assigned directly to the user or through another group.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User removed from group successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "User removed from group successfully",
                              "data": null,
                              "timestamp": "2026-06-10T08:45:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group or user not found")
    })
    ResponseEntity<ApiResponse<String>> removeMember(
            @Parameter(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab", required = true)
            @PathVariable String groupId,
            @Parameter(description = "Keycloak user UUID to remove", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d", required = true)
            @PathVariable String userId);
}
