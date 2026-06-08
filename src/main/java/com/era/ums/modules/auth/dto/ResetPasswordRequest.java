package com.era.ums.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ResetPasswordRequest {

    @NotBlank(message = "username is required")
    private String username;

    @NotBlank(message = "temporaryPassword is required")
    private String temporaryPassword;

    @NotBlank(message = "newPassword is required")
    private String newPassword;
}
