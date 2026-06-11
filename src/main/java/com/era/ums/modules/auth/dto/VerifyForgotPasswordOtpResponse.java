package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Schema(description = "Response returned after a successful OTP verification")
@Getter
@Builder
public class VerifyForgotPasswordOtpResponse {

    @Schema(description = "Single-use token required for the final password reset step. Valid for 10 minutes.", example = "a3f7c812-1b4e-4d9a-bb23-7f5e2c9d0a11")
    private String verificationToken;
}
