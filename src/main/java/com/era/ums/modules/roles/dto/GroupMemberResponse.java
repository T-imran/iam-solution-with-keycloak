package com.era.ums.modules.roles.dto;

import lombok.Builder;
import lombok.Getter;

/**
        * Lightweight user representation returned when listing group members.
        * Sourced from Keycloak's UserRepresentation — only fields relevant
        * to group membership are surfaced here.
        */
@Getter
@Builder
public class GroupMemberResponse {

    private String userId; // keycloakId
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private boolean enabled;
}
