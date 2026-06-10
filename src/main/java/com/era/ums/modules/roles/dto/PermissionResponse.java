package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Schema(description = "A single permission — a non-composite client role representing one action a user can perform")
@Getter
@Builder
public class PermissionResponse {

    @Schema(description = "Keycloak role UUID", example = "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d")
    private String id;

    @Schema(description = "Permission name in uppercase with underscores", example = "USER_VIEW")
    private String name;

    @Schema(description = "Description of what this permission allows", example = "Allows viewing user profiles and the user list")
    private String description;

    @Schema(description = "Keycloak client UUID this permission belongs to", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    private String clientId;
}
