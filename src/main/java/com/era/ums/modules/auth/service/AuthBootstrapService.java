package com.era.ums.modules.auth.service;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/**
 * Legacy bootstrap hook kept only as a placeholder.
 * Keycloak-only mode does not create local UMS user rows.
 */
@Service
public class AuthBootstrapService {

    public void bootstrapCurrentUserIfMissing(Jwt jwt) {
        /*
         * LEGACY DB BOOTSTRAP (inactive)
         *
         * BootstrapUserRequest request = BootstrapUserRequest.builder()
         *     .keycloakId(jwt.getSubject())
         *     .username(jwt.getClaimAsString("preferred_username"))
         *     .email(jwt.getClaimAsString("email"))
         *     .firstName(jwt.getClaimAsString("given_name"))
         *     .lastName(jwt.getClaimAsString("family_name"))
         *     .build();
         *
         * userService.bootstrapUserIfMissing(request);
         */
    }
}
