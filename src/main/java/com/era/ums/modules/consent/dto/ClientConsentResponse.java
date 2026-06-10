package com.era.ums.modules.consent.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * A user who has consented to a specific client, with the scopes they granted.
 * Returned by the "all users who consented to a client" API.
 */
@Getter
@Builder
public class ClientConsentResponse {

    private String userId;
    private String username;
    private String email;
    private List<String> grantedScopes;
    private String createdDate;   // ISO 8601 UTC, or null if not provided by Keycloak
}
