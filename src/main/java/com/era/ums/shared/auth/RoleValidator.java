package com.era.ums.shared.auth;

import com.era.ums.shared.exception.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;

@Component
public class RoleValidator {

    private static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";

    public void requireSuperAdmin() {
        Jwt jwt = extractJwt();

        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null) {
            Collection<?> roles = (Collection<?>) realmAccess.get("roles");
            if (roles != null && roles.contains(ROLE_SUPER_ADMIN)) {
                return;
            }
        }

        throw new AccessDeniedException("Access denied: SUPER_ADMIN role required");
    }

    public boolean isSuperAdmin() {
        try {
            requireSuperAdmin();
            return true;
        } catch (AccessDeniedException ex) {
            return false;
        }
    }

    private Jwt extractJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException("Unauthenticated request");
        }

        return jwt;
    }
}
