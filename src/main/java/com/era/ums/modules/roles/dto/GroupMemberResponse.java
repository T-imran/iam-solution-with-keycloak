package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Schema(description = "Lightweight user profile returned when listing group members")
@Getter
@Builder
public class GroupMemberResponse {

    @Schema(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d")
    private String userId;

    @Schema(description = "User's login username", example = "ahmed.khan")
    private String username;

    @Schema(description = "User's email address", example = "ahmed.khan@era.com")
    private String email;

    @Schema(description = "User's first name", example = "Ahmed")
    private String firstName;

    @Schema(description = "User's last name", example = "Khan")
    private String lastName;

    @Schema(description = "Whether the user account is active", example = "true")
    private boolean enabled;
}
