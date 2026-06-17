package com.era.ums.shared.auth;

import com.era.ums.shared.exception.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class RoleValidator {

    // Realm roles allowed to access the admin APIs. The legacy "ROLE_SUPER_ADMIN"
    // is intentionally no longer accepted — assign SUPER_ADMIN or ADMIN instead.
    private static final Set<String> ADMIN_ROLES = Set.of("SUPER_ADMIN", "ADMIN");

    public void requireAdminAccess() {
        Jwt jwt = extractJwt();

        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
            boolean allowed = roles.stream()
                    .filter(Objects::nonNull)
                    .map(Object::toString)
                    .anyMatch(ADMIN_ROLES::contains);
            if (allowed) {
                return;
            }
        }

        throw new AccessDeniedException("Access denied: SUPER_ADMIN or ADMIN role required");
    }

    public boolean hasAdminAccess() {
        try {
            requireAdminAccess();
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
