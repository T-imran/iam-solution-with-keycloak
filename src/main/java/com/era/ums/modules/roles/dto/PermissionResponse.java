package com.era.ums.modules.roles.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Represents a single permission (client role) returned to the API surface.
 * Permissions are non-composite client roles — they represent
 * a single action a user can perform within a client application.
 * Example: USER_CREATE, USER_VIEW, LOAN_APPROVE
 */
@Getter
@Builder
public class PermissionResponse {

    private String id;
    private String name;
    private String description;
    private String clientId;      // the client UUID this permission belongs to
}

