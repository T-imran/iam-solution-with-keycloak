package com.era.ums.modules.users.dto;

import com.era.ums.shared.enums.SyncStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class UserResponse {
    private Long id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String keycloakId;
    private Boolean isActive;
    private SyncStatus syncStatus;
    private Instant createdAt;
    private Instant updatedAt;
}

