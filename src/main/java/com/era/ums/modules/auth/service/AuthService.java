package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAuthClient;
import com.era.ums.modules.auth.dto.LoginRequest;
import com.era.ums.modules.auth.dto.LogoutRequest;
import com.era.ums.modules.auth.dto.RefreshRequest;
import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.shared.exception.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final KeycloakAuthClient keycloakAuthClient;
    private final TokenResourceAccessService tokenResourceAccessService;

    public AuthService(
            KeycloakAuthClient keycloakAuthClient,
            TokenResourceAccessService tokenResourceAccessService) {
        this.keycloakAuthClient = keycloakAuthClient;
        this.tokenResourceAccessService = tokenResourceAccessService;
    }

    public TokenResponse login(LoginRequest request) {
        TokenResponse tokenResponse = keycloakAuthClient.login(request.getUsername(), request.getPassword());

        if (!tokenResourceAccessService.hasClientAccess(tokenResponse.getAccessToken(), request.getClientId())) {
            throw new AccessDeniedException(
                    "User does not have access to the requested client: " + request.getClientId());
        }

        return tokenResponse;
    }

    public TokenResponse refresh(RefreshRequest request) {
        return keycloakAuthClient.refresh(request.getRefreshToken());
    }

    public void logout(LogoutRequest request) {
        keycloakAuthClient.logout(request.getRefreshToken());
    }
}
