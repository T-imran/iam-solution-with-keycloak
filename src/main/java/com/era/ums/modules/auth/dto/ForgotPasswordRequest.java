package com.era.ums.modules.auth.dto;

import com.era.ums.shared.enums.OtpRequestMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ForgotPasswordRequest {

    @NotNull(message = "requestMethod is required")
    private OtpRequestMethod requestMethod;

    @NotBlank(message = "identifier is required")
    private String identifier;
}
