package com.era.ums.modules.roles.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Getter
public class AssignUserRoleRequest {

    /**
     * The client UUID that owns the role bundle.
     * Required because user role-mappings are client-scoped in Keycloak.
     */
    @NotBlank(message = "Client UUID is required")
    private String clientUuid;

    /**
     * The name of the role bundle (composite client role) to assign directly to the user.
     */
    @NotBlank(message = "Role name is required")
    private String roleName;
}