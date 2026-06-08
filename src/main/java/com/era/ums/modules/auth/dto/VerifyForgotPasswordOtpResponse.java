package com.era.ums.modules.auth.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class VerifyForgotPasswordOtpResponse {

    private String verificationToken;
}
