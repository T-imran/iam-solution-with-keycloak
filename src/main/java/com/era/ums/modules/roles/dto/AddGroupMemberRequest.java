package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Schema(description = "Request body for adding a user to a group")
@Getter
public class AddGroupMemberRequest {

    @Schema(description = "Keycloak user UUID of the user to add to the group", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d")
    @NotBlank(message = "user ID is required")
    private String userID;
}
