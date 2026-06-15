package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Schema(description = "Request body for creating a new permission")
@Getter
public class CreatePermissionRequest {

    @Schema(description = "Permission name — must be uppercase with underscores only. Represents a single action a user can perform.", example = "USER_CREATE")
    @NotBlank(message = "Permission name is required")
    @Size(max = 100, message = "Permission name must be at most 100 characters")
    @Pattern(
            regexp = "^[A-Z][A-Z0-9_]*$",
            message = "Permission name must be uppercase with underscores only (e.g. USER_CREATE)"
    )
    private String name;

    @Schema(description = "Human-readable description of what this permission allows", example = "Allows creating new user accounts")
    @Size(max = 255, message = "Description must be at most 255 characters")
    private String description;
}
