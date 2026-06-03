package com.era.ums.modules.auth.service;

import com.era.ums.modules.users.dto.BootstrapUserRequest;
import com.era.ums.modules.users.service.UserService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/**
 * Bootstrap service to register the currently logged-in JWT user into UMS.
 * Useful for dev/local environments where you want to quickly register
 * an existing Keycloak user without using the full create-user API flow.
 */
@Service
public class AuthBootstrapService {

    private final UserService userService;

    public AuthBootstrapService(UserService userService) {
        this.userService = userService;
    }

    public void bootstrapCurrentUserIfMissing(Jwt jwt) {
        BootstrapUserRequest request = BootstrapUserRequest.builder()
                .keycloakId(jwt.getSubject())
                .username(jwt.getClaimAsString("preferred_username"))
                .email(jwt.getClaimAsString("email"))
                .firstName(jwt.getClaimAsString("given_name"))
                .lastName(jwt.getClaimAsString("family_name"))
                .build();

        userService.bootstrapUserIfMissing(request);
    }
}
