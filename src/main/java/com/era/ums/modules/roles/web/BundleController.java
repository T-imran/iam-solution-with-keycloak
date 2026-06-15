package com.era.ums.modules.roles.web;

import com.era.ums.modules.roles.dto.AssignPermissionsRequest;
import com.era.ums.modules.roles.dto.CreateRoleBundleRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
import com.era.ums.modules.roles.dto.RoleBundleResponse;
import com.era.ums.modules.roles.service.BundleService;
import com.era.ums.modules.roles.swagger.BundleControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
public class BundleController implements BundleControllerDocs {

    private final BundleService bundleService;

    public BundleController(BundleService bundleService) {
        this.bundleService = bundleService;
    }

    // ---------------------------------------------------------------
    // Bundle CRUD
    // ---------------------------------------------------------------

    // TODO: @PreAuthorize("hasAuthority('BUNDLE_CREATE')")
    @PostMapping("/clients/{clientUuid}/roles")
    public ResponseEntity<ApiResponse<RoleBundleResponse>> createBundle(
            @PathVariable String clientUuid,
            @Valid @RequestBody CreateRoleBundleRequest request) {

        RoleBundleResponse response = bundleService.createBundle(clientUuid, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Role bundle created successfully"));
    }

    // TODO: @PreAuthorize("hasAuthority('BUNDLE_VIEW')")
    @GetMapping("/clients/{clientUuid}/roles")
    public ResponseEntity<ApiResponse<PagedResponse<RoleBundleResponse>>> listBundles(
            @PathVariable String clientUuid,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        bundleService.listBundles(clientUuid, page, size)));
    }

    // TODO: @PreAuthorize("hasAuthority('BUNDLE_VIEW')")
    @GetMapping("/clients/{clientUuid}/roles/{name}")
    public ResponseEntity<ApiResponse<RoleBundleResponse>> getBundle(
            @PathVariable String clientUuid,
            @PathVariable String name) {

        return ResponseEntity.ok(
                ApiResponse.success(bundleService.getBundle(clientUuid, name)));
    }

    // TODO: @PreAuthorize("hasAuthority('BUNDLE_DELETE')")
    @DeleteMapping("/clients/{clientUuid}/roles/{name}")
    public ResponseEntity<ApiResponse<String>> deleteBundle(
            @PathVariable String clientUuid,
            @PathVariable String name) {

        bundleService.deleteBundle(clientUuid, name);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Role bundle deleted successfully"));
    }

    // ---------------------------------------------------------------
    // Permission composition
    // ---------------------------------------------------------------

    // TODO: @PreAuthorize("hasAuthority('BUNDLE_ASSIGN')")
    @PostMapping("/clients/{clientUuid}/roles/{name}/permissions")
    public ResponseEntity<ApiResponse<RoleBundleResponse>> assignPermissions(
            @PathVariable String clientUuid,
            @PathVariable String name,
            @Valid @RequestBody AssignPermissionsRequest request) {

        RoleBundleResponse response =
                bundleService.assignPermissions(clientUuid, name, request);
        return ResponseEntity.ok(
                ApiResponse.success(response, "Permissions assigned successfully"));
    }

    // TODO: @PreAuthorize("hasAuthority('BUNDLE_VIEW')")
    @GetMapping("/clients/{clientUuid}/roles/{name}/permissions")
    public ResponseEntity<ApiResponse<List<PermissionResponse>>> listBundlePermissions(
            @PathVariable String clientUuid,
            @PathVariable String name) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        bundleService.listBundlePermissions(clientUuid, name)));
    }

    // TODO: @PreAuthorize("hasAuthority('BUNDLE_ASSIGN')")
    @DeleteMapping("/clients/{clientUuid}/roles/{name}/permissions/{permissionName}")
    public ResponseEntity<ApiResponse<RoleBundleResponse>> removePermission(
            @PathVariable String clientUuid,
            @PathVariable String name,
            @PathVariable String permissionName) {

        bundleService.removePermissionFromBundle(clientUuid, name, permissionName);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Permission removed from bundle successfully"));
    }
}