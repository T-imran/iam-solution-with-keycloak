package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Schema(description = "JWT token set issued by Keycloak on successful login or token refresh")
@Getter
@Builder
public class TokenResponse {

    @Schema(description = "Short-lived JWT used to authenticate API requests. Include as Bearer token in the Authorization header.", example = "eyJhbGciOiJSUzI1NiIsInR5...")
    private String accessToken;

    @Schema(description = "Long-lived token used to obtain a new access token without re-authenticating. Store securely and never expose it publicly.", example = "eyJhbGciOiJIUzI1NiIsInR5...")
    private String refreshToken;

    @Schema(description = "OpenID Connect ID token containing user identity claims", example = "eyJhbGciOiJSUzI1NiIsInR5...")
    private String idToken;

    @Schema(description = "Token type — always Bearer", example = "Bearer")
    private String tokenType;

    @Schema(description = "Space-separated list of OAuth2 scopes granted", example = "openid profile email")
    private String scope;

    @Schema(description = "Access token lifetime in seconds", example = "300")
    private Integer expiresIn;

    @Schema(description = "Refresh token lifetime in seconds", example = "1800")
    private Integer refreshExpiresIn;

    @Schema(description = "Alias for refreshExpiresIn — included for compatibility", example = "1800")
    private Integer refreshTokenExpiresIn;
}
