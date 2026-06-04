package com.era.ums.modules.auth.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CurrentUserResponse {
    private String id; // Keycloak user id
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private Boolean isActive;
    private Instant createdAt;
}
