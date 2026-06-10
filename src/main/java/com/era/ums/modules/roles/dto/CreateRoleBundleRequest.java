package com.era.ums.modules.roles.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Getter
public class CreateRoleBundleRequest {

    @NotBlank(message = "Bundle name is required")
    @Size(max = 100, message = "Bundle name must be at most 100 characters")
    @Pattern(
            regexp = "^[A-Z][A-Z0-9_]*$",
            message = "Bundle name must be uppercase with underscores only (e.g. LOAN_MANAGER)"
    )
    private String name;

    @Size(max = 255, message = "Description must be at most 255 characters")
    private String description;
}
