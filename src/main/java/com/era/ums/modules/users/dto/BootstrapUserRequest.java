package com.era.ums.modules.users.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BootstrapUserRequest {
    private String keycloakId;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
}

