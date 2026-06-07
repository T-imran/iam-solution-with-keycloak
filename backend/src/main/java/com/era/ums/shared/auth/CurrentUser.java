package com.era.ums.shared.auth;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * Shared representation of the current authenticated user.
 * Built from Keycloak JWT/admin profile data.
 */
@Getter
@Builder
public class CurrentUser {
    private String id; // Keycloak user id
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private Boolean isActive;
    private Instant createdAt;
}
