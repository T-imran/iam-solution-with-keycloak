package com.era.ums.modules.roles.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Schema(description = "Request body for creating a new role bundle")
@Getter
public class CreateRoleBundleRequest {

    @Schema(description = "Bundle name — must be uppercase with underscores only. This name is used when assigning the bundle to groups or users.", example = "BRANCH_MANAGER")
    @NotBlank(message = "Bundle name is required")
    @Size(max = 100, message = "Bundle name must be at most 100 characters")
    @Pattern(
            regexp = "^[A-Z][A-Z0-9_]*$",
            message = "Bundle name must be uppercase with underscores only (e.g. LOAN_MANAGER)"
    )
    private String name;

    @Schema(description = "Human-readable description of what this role bundle is for", example = "All permissions required for branch management operations")
    @Size(max = 255, message = "Description must be at most 255 characters")
    private String description;
}
