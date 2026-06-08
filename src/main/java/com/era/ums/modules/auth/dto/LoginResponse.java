package com.era.ums.modules.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginResponse {

    private boolean requiresPasswordReset;
    private TokenResponse token;
    private String username;
    private String clientId;
}
