package com.era.ums.modules.auth.dto;

import com.era.ums.shared.enums.OtpRequestMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "Request body for initiating the forgot-password OTP flow")
@Getter
@Setter
@NoArgsConstructor
public class ForgotPasswordRequest {

    @Schema(description = "Delivery method for the OTP — EMAIL sends to the user's email address, MOBILE sends via SMS", example = "EMAIL")
    @NotNull(message = "requestMethod is required")
    private OtpRequestMethod requestMethod;

    @Schema(description = "The user's email address (if requestMethod is EMAIL) or mobile number (if requestMethod is MOBILE)", example = "ahmed.khan@era.com")
    @NotBlank(message = "identifier is required")
    private String identifier;
}
