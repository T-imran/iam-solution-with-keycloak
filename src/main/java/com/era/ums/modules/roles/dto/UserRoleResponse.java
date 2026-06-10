package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Schema(description = "A role bundle assignment on a user — either assigned directly or inherited through group membership")
@Getter
@Builder
public class UserRoleResponse {

    @Schema(description = "Keycloak role UUID", example = "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e")
    private String roleId;

    @Schema(description = "Role bundle name", example = "BRANCH_MANAGER")
    private String roleName;

    @Schema(description = "Keycloak client UUID this bundle belongs to", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    private String clientId;

    @Schema(description = "How the user received this role. DIRECT means assigned directly to the user. GROUP means inherited through group membership.")
    private RoleSource source;

    @Schema(description = "Name of the group this role was inherited from. Null when source is DIRECT.", example = "Dhaka Branch Managers")
    private String groupName;

    @Schema(description = "UUID of the group this role was inherited from. Null when source is DIRECT.", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab")
    private String groupId;

    public enum RoleSource {
        DIRECT, GROUP
    }
}
