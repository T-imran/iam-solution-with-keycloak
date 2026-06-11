package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Schema(description = "A role bundle — a named collection of permissions. Bundles are assigned to groups or users to grant access.")
@Getter
@Builder
public class RoleBundleResponse {

    @Schema(description = "Keycloak role UUID", example = "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e")
    private String id;

    @Schema(description = "Role bundle name in uppercase with underscores", example = "BRANCH_MANAGER")
    private String name;

    @Schema(description = "Description of what this bundle is for", example = "All permissions required for branch management operations")
    private String description;

    @Schema(description = "Keycloak client UUID this bundle belongs to", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    private String clientId;

    @Schema(description = "Permissions assigned to this bundle. Empty list means the bundle exists but has no permissions yet.")
    private List<PermissionResponse> permissions;
}
