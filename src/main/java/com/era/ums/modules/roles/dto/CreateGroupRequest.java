package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Schema(description = "Request body for creating a new group")
@Getter
public class CreateGroupRequest {

    @Schema(description = "Group name — must be unique across the realm", example = "Dhaka Branch Managers")
    @NotBlank(message = "Group name is required")
    @Size(max = 150, message = "Group name must be at most 150 characters")
    private String name;

    @Schema(description = "Optional description of the group's purpose", example = "Manages all branch operations in the Dhaka region")
    @Size(max = 255, message = "Description must be at most 255 characters")
    private String description;
}
