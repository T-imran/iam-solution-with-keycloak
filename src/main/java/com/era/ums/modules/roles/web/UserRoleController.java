package com.era.ums.modules.roles.web;

import com.era.ums.modules.roles.dto.AssignUserRoleRequest;
import com.era.ums.modules.roles.dto.UserRoleResponse;
import com.era.ums.modules.roles.service.UserRoleService;
import com.era.ums.shared.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Handles direct user ↔ role bundle assignments.
 *
 * Path is user-centric (/api/users/{keycloakId}/roles) for REST clarity.
 * Controller lives in the roles package for module boundary clarity.
 *
 * Group-inherited roles are READ-ONLY here — they surface in GET for visibility
 * but can only be managed through the group endpoints.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserRoleController {

    private final UserRoleService userRoleService;

    public UserRoleController(UserRoleService userRoleService) {
        this.userRoleService = userRoleService;
    }

    /**
     * Assigns a role bundle directly to a user.
     * Does not affect any group memberships.
     */
    // TODO: @PreAuthorize("hasAuthority('USER_ROLE_ASSIGN')")
    @PostMapping("/{UserID}/roles")
    public ResponseEntity<ApiResponse<String>> assignRole(
            @PathVariable String UserID,
            @Valid @RequestBody AssignUserRoleRequest request) {

        userRoleService.assignRole(UserID, request);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Role assigned to user successfully"));
    }

    /**
     * Lists all roles for a user — direct assignments and group-inherited ones.
     * Each entry includes source (DIRECT or GROUP) and groupName when applicable.
     * Useful for the admin to understand the full permission picture for a user.
     */
    // TODO: @PreAuthorize("hasAuthority('USER_ROLE_VIEW')")
    @GetMapping("/{UserID}/roles")
    public ResponseEntity<ApiResponse<List<UserRoleResponse>>> listRoles(
            @PathVariable String UserID) {

        return ResponseEntity.ok(
                ApiResponse.success(userRoleService.listRoles(UserID)));
    }

    /**
     * Removes a direct role assignment from a user.
     * clientUuid is required as a query param to scope the Keycloak call.
     *
     * Returns 400 if the role is only group-inherited — the admin
     * must remove the user from the group instead.
     *
     * DELETE /api/users/{keycloakId}/roles/{roleName}?clientUuid={clientUuid}
     */
    // TODO: @PreAuthorize("hasAuthority('USER_ROLE_ASSIGN')")
    @DeleteMapping("/{UserID}/roles/{roleName}")
    public ResponseEntity<ApiResponse<String>> removeRole(
            @PathVariable String UserID,
            @PathVariable String roleName,
            @RequestParam String clientUuid) {

        userRoleService.removeRole(UserID, clientUuid, roleName);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Role removed from user successfully"));
    }
}