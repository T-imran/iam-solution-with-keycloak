package com.era.ums.modules.auth.dto;

import com.era.ums.shared.enums.OtpRequestMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "Request body for resending the forgot-password OTP")
@Getter
@Setter
@NoArgsConstructor
public class ResendOtpRequest {

    @Schema(description = "Must match the requestMethod used in the original request-otp step", example = "EMAIL")
    @NotNull(message = "requestMethod is required")
    private OtpRequestMethod requestMethod;

    @Schema(description = "The user's email address (if requestMethod is EMAIL) or mobile number (if requestMethod is MOBILE)", example = "ahmed.khan@era.com")
    @NotBlank(message = "identifier is required")
    private String identifier;
}
