package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;

import java.util.List;

@Schema(description = "Request body for assigning permissions to a role bundle")
@Getter
public class AssignPermissionsRequest {

    @Schema(description = "Names of the permissions to assign to this bundle. Each name must match an existing permission in the same client.", example = "[\"USER_VIEW\", \"USER_CREATE\", \"LOAN_APPROVE\"]")
    @NotEmpty(message = "At least one permission name is required")
    private List<String> permissionNames;
}
