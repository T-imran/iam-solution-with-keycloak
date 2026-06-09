package com.era.ums.modules.users.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;

@Getter
public class UpdateUserStatusRequest {

    @NotNull(message = "enabled status is required")
    private Boolean enabled;
}
