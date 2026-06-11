package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Schema(description = "Request body for assigning a role bundle directly to a user")
@Getter
public class AssignUserRoleRequest {

    @Schema(description = "Keycloak client UUID that owns the role bundle. Required because user role-mappings are client-scoped in Keycloak.", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    @NotBlank(message = "Client UUID is required")
    private String clientUuid;

    @Schema(description = "Name of the role bundle to assign to the user. Must match an existing bundle in the specified client.", example = "BRANCH_MANAGER")
    @NotBlank(message = "Role name is required")
    private String roleName;
}
