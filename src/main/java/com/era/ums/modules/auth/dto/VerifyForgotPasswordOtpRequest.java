package com.era.ums.modules.auth.dto;

import com.era.ums.shared.enums.OtpRequestMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "Request body for verifying the OTP sent during the forgot-password flow")
@Getter
@Setter
@NoArgsConstructor
public class VerifyForgotPasswordOtpRequest {

    @Schema(description = "Must match the requestMethod used in the request-otp step", example = "EMAIL")
    @NotNull(message = "requestMethod is required")
    private OtpRequestMethod requestMethod;

    @Schema(description = "Must match the identifier used in the request-otp step", example = "ahmed.khan@era.com")
    @NotBlank(message = "identifier is required")
    private String identifier;

    @Schema(description = "6-digit OTP received by the user via email or SMS. On local/dev profiles use 123456.", example = "123456")
    @NotBlank(message = "otp is required")
    private String otp;
}
