package com.era.ums.modules.users.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class UserResponse {
    private String id; // Keycloak user id
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String mobileNumber;
    private Boolean isActive;
    private Boolean forceChangePassword;
    private Instant createdAt;
    private Instant updatedAt;
}
