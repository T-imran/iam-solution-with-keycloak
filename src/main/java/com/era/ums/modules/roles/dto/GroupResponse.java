package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Schema(description = "Group details including assigned role bundles and member count")
@Getter
@Builder
public class GroupResponse {

    @Schema(description = "Keycloak group UUID", example = "c1d2e3f4-a5b6-7890-cdef-1234567890ab")
    private String id;

    @Schema(description = "Group name", example = "Dhaka Branch Managers")
    private String name;

    @Schema(description = "Full path of the group in Keycloak (includes parent groups if nested)", example = "/Dhaka Branch Managers")
    private String path;

    @Schema(description = "Role bundles currently assigned to this group. Each member of the group inherits all permissions from these bundles.")
    private List<RoleBundleResponse> assignedRoles;

    @Schema(description = "Number of users in this group. Only populated on single GET — always 0 in list responses to avoid N+1 calls.", example = "12")
    private int memberCount;
}
