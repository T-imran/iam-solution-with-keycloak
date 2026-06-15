package com.era.ums.modules.users.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;

@Schema(description = "Request body for enabling or disabling a user account")
@Getter
public class UpdateUserStatusRequest {

    @Schema(description = "Set to true to enable the account, false to disable it", example = "false")
    @NotNull(message = "enabled status is required")
    private Boolean enabled;
}
