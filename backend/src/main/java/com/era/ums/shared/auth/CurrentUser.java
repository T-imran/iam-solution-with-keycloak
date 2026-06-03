package com.era.ums.shared.auth;

import com.era.ums.shared.enums.SyncStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * Shared representation of the current authenticated user.
 * Used across modules to avoid circular dependencies.
 * Built from the UMS users table after JWT validation.
 */
@Getter
@Builder
public class CurrentUser {
    private Long id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String keycloakId;
    private Boolean isActive;
    private SyncStatus syncStatus;
    private Instant createdAt;
}

