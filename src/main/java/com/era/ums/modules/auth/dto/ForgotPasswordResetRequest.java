package com.era.ums.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ForgotPasswordResetRequest {

    @NotBlank(message = "verificationToken is required")
    private String verificationToken;

    @NotBlank(message = "newPassword is required")
    private String newPassword;
}
