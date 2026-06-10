package com.era.ums.modules.roles.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;

import java.util.List;

@Getter
public class AssignPermissionsRequest {

    /**
     * Names of the permissions (non-composite client roles) to assign
     * to this bundle. Each name must match an existing permission
     * in the same client — Keycloak will reject unknown role names.
     *
     * Example: ["USER_CREATE", "USER_VIEW", "LOAN_APPROVE"]
     */
    @NotEmpty(message = "At least one permission name is required")
    private List<String> permissionNames;
}
