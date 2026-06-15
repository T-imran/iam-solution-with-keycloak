package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Schema(description = "Request body for assigning a role bundle to a group")
@Getter
public class AssignRoleBundleRequest {

    @Schema(description = "Keycloak client UUID that owns the role bundle. Required because groups are realm-level but bundles are client-scoped.", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    @NotBlank(message = "Client UUID is required")
    private String clientUuid;

    @Schema(description = "Name of the role bundle to assign to the group. Must match an existing bundle in the specified client.", example = "BRANCH_MANAGER")
    @NotBlank(message = "Role bundle name is required")
    private String roleName;
}
