package com.era.ums.modules.auth.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TokenResponse {

    private String accessToken;
    private String refreshToken;
    private String idToken;
    private String tokenType;
    private String scope;
    private Integer expiresIn;
    private Integer refreshExpiresIn;
    private Integer refreshTokenExpiresIn;
}
