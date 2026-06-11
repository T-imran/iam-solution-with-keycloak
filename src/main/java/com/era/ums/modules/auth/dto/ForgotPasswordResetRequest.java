package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "Request body for resetting the password using a verified OTP session token")
@Getter
@Setter
@NoArgsConstructor
public class ForgotPasswordResetRequest {

    @Schema(description = "The verificationToken returned by the verify-otp endpoint. Valid for 10 minutes and single-use only.", example = "a3f7c812-1b4e-4d9a-bb23-7f5e2c9d0a11")
    @NotBlank(message = "verificationToken is required")
    private String verificationToken;

    @Schema(description = "The new password the user wants to set", example = "NewSecure@9876")
    @NotBlank(message = "newPassword is required")
    private String newPassword;
}
