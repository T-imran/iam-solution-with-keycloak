package com.era.ums.modules.roles.web;

import com.era.ums.modules.roles.dto.CreatePermissionRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
import com.era.ums.modules.roles.service.RoleService;
import com.era.ums.modules.roles.swagger.RoleControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/roles")
public class RoleController implements RoleControllerDocs {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    // ---------------------------------------------------------------
    // Permissions (non-composite client roles)
    // ---------------------------------------------------------------

    // TODO: @PreAuthorize("hasAuthority('PERMISSION_CREATE')")
    @PostMapping("/clients/{clientUuid}/permissions")
    public ResponseEntity<ApiResponse<PermissionResponse>> createPermission(
            @PathVariable String clientUuid,
            @Valid @RequestBody CreatePermissionRequest request) {

        PermissionResponse response = roleService.createPermission(clientUuid, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Permission created successfully"));
    }

    // TODO: @PreAuthorize("hasAuthority('PERMISSION_VIEW')")
    @GetMapping("/clients/{clientUuid}/permissions")
    public ResponseEntity<ApiResponse<PagedResponse<PermissionResponse>>> listPermissions(
            @PathVariable String clientUuid,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        roleService.listPermissions(clientUuid, page, size)));
    }

    // TODO: @PreAuthorize("hasAuthority('PERMISSION_VIEW')")
    @GetMapping("/clients/{clientUuid}/permissions/{name}")
    public ResponseEntity<ApiResponse<PermissionResponse>> getPermission(
            @PathVariable String clientUuid,
            @PathVariable String name) {

        return ResponseEntity.ok(
                ApiResponse.success(roleService.getPermission(clientUuid, name)));
    }

    // TODO: @PreAuthorize("hasAuthority('PERMISSION_DELETE')")
    @DeleteMapping("/clients/{clientUuid}/permissions/{name}")
    public ResponseEntity<ApiResponse<String>> deletePermission(
            @PathVariable String clientUuid,
            @PathVariable String name) {

        roleService.deletePermission(clientUuid, name);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Permission deleted successfully"));
    }
}
