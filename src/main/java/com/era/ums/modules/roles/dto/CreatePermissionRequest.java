package com.era.ums.modules.roles.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Getter
public class CreatePermissionRequest {

    @NotBlank(message = "Permission name is required")
    @Size(max = 100, message = "Permission name must be at most 100 characters")
    @Pattern(
            regexp = "^[A-Z][A-Z0-9_]*$",
            message = "Permission name must be uppercase with underscores only (e.g. USER_CREATE)"
    )
    private String name;

    @Size(max = 255, message = "Description must be at most 255 characters")
    private String description;
}