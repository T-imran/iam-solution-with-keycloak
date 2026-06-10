package com.era.ums.modules.roles.web;

import com.era.ums.modules.roles.dto.*;
import com.era.ums.modules.roles.service.GroupService;
import com.era.ums.modules.roles.swagger.GroupControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/groups")
public class GroupController implements GroupControllerDocs {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    // ---------------------------------------------------------------
    // Group CRUD
    // ---------------------------------------------------------------

    // TODO: @PreAuthorize("hasAuthority('GROUP_CREATE')")
    @PostMapping
    public ResponseEntity<ApiResponse<GroupResponse>> createGroup(
            @Valid @RequestBody CreateGroupRequest request) {

        GroupResponse response = groupService.createGroup(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Group created successfully"));
    }

    // TODO: @PreAuthorize("hasAuthority('GROUP_VIEW')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<GroupResponse>>> listGroups(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(groupService.listGroups(page, size)));
    }

    // TODO: @PreAuthorize("hasAuthority('GROUP_VIEW')")
    @GetMapping("/{groupId}")
    public ResponseEntity<ApiResponse<GroupResponse>> getGroup(
            @PathVariable String groupId) {

        return ResponseEntity.ok(
                ApiResponse.success(groupService.getGroup(groupId)));
    }

    // TODO: @PreAuthorize("hasAuthority('GROUP_DELETE')")
    @DeleteMapping("/{groupId}")
    public ResponseEntity<ApiResponse<String>> deleteGroup(
            @PathVariable String groupId) {

        groupService.deleteGroup(groupId);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Group deleted successfully"));
    }

    // ---------------------------------------------------------------
    // Role bundle assignment
    // ---------------------------------------------------------------

    // TODO: @PreAuthorize("hasAuthority('GROUP_ASSIGN_ROLE')")
    @PostMapping("/{groupId}/roles")
    public ResponseEntity<ApiResponse<GroupResponse>> assignRoleBundle(
            @PathVariable String groupId,
            @Valid @RequestBody AssignRoleBundleRequest request) {

        GroupResponse response = groupService.assignRoleBundle(groupId, request);
        return ResponseEntity.ok(
                ApiResponse.success(response, "Role bundle assigned to group successfully"));
    }

    // TODO: @PreAuthorize("hasAuthority('GROUP_VIEW')")
    @GetMapping("/{groupId}/roles")
    public ResponseEntity<ApiResponse<List<RoleBundleResponse>>> listGroupRoles(
            @PathVariable String groupId) {

        return ResponseEntity.ok(
                ApiResponse.success(groupService.listGroupRoles(groupId)));
    }

    /**
     * clientUuid is required as a query param — groups are realm-level but
     * role bundles are client-scoped, so we need the client to scope the
     * Keycloak role-mappings DELETE call correctly.
     *
     * DELETE /api/groups/{groupId}/roles/{roleName}?clientUuid={clientUuid}
     */
    // TODO: @PreAuthorize("hasAuthority('GROUP_ASSIGN_ROLE')")
    @DeleteMapping("/{groupId}/roles/{roleName}")
    public ResponseEntity<ApiResponse<String>> removeRoleBundle(
            @PathVariable String groupId,
            @PathVariable String roleName,
            @RequestParam String clientUuid) {

        groupService.removeRoleBundle(groupId, clientUuid, roleName);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Role bundle removed from group successfully"));
    }

    // ---------------------------------------------------------------
    // Members
    // ---------------------------------------------------------------

    // TODO: @PreAuthorize("hasAuthority('GROUP_VIEW')")
    @GetMapping("/{groupId}/users")
    public ResponseEntity<ApiResponse<PagedResponse<GroupMemberResponse>>> listMembers(
            @PathVariable String groupId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(groupService.listMembers(groupId, page, size)));
    }

    // TODO: @PreAuthorize("hasAuthority('GROUP_MANAGE_MEMBERS')")
    @PostMapping("/{groupId}/users")
    public ResponseEntity<ApiResponse<String>> addMember(
            @PathVariable String groupId,
            @Valid @RequestBody AddGroupMemberRequest request) {

        groupService.addMember(groupId, request);
        return ResponseEntity.ok(
                ApiResponse.success(null, "User added to group successfully"));
    }

    // TODO: @PreAuthorize("hasAuthority('GROUP_MANAGE_MEMBERS')")
    @DeleteMapping("/{groupId}/users/{userId}")
    public ResponseEntity<ApiResponse<String>> removeMember(
            @PathVariable String groupId,
            @PathVariable String userId) {

        groupService.removeMember(groupId, userId);
        return ResponseEntity.ok(
                ApiResponse.success(null, "User removed from group successfully"));
    }
}
